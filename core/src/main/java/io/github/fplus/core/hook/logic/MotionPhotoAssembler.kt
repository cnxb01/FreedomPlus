// Kotlin · MotionPhotoAssembler.kt · Android 7+ · 图文动图组装为动态照片（Google Motion Photo + 荣耀尾标）
package io.github.fplus.core.hook.logic

import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import com.freegang.ktutils.log.KLogCat
import io.github.fplus.core.helper.MotionPhotoJpeg
import java.io.File
import java.io.IOException

/**
 * 把「静态图 + 动图视频」组装成单文件动态照片（实况照片）。
 *
 * 输出格式 = Google Motion Photo（JPEG + XMP + MP4）+ 荣耀/华为 60 字节 LIVE_ 尾标，
 * 一份文件同时满足：
 *   - Google Pixel / 通用相册（读 XMP 的 Item:Length）
 *   - 小米 / OPPO（读 XMP 的 MicroVideo 兼容字段）
 *   - 荣耀 / 华为（读文件末尾 60 字节 LIVE_ 尾标）
 *
 * 组装失败时返回 null，调用方回退为「静态图 + 视频」分开保存，不中断整批下载。
 */
internal object MotionPhotoAssembler {
    private const val TAG = "MotionPhotoAssembler"

    /**
     * 组装动态照片。
     *
     * @param still      静态图文件（HEIC/VVIC 会就地转 JPEG，或直接是 JPEG）。
     * @param video      动图视频文件（MP4，含 AVC/HEVC 视频轨）。
     * @param output     输出文件（.jpg）。
     * @return 成功返回输出文件，失败返回 null（并清理输出文件）。
     */
    fun assemble(still: File, video: File, output: File): File? {
        return runCatching {
            if (!still.isFile || !video.isFile || still.length() <= 0L || video.length() <= 0L) {
                throw IOException("动态照片源文件缺失")
            }
            // 静态图必须能转成 JPEG（HEIC/VVIC 就地转码，普通 JPEG 原样）。
            HeifTranscoder.transcodeInPlace(still)
            if (!isJpeg(still)) throw IOException("静态图无法转为 JPEG")

            val frameCount = countVideoFrames(video)
            if (frameCount <= 0) throw IOException("动图视频无有效帧")

            val layout = MotionPhotoJpeg.write(still, video, output)
            MotionPhotoJpeg.appendHonorTail(output, layout.video_length, frameCount)
            KLogCat.tagI(TAG, "动态照片组装完成；动轨=${layout.video_length}B，帧数=$frameCount，封面=0")
            output
        }.getOrElse { error ->
            KLogCat.tagI(TAG, "动态照片组装失败：${error.javaClass.simpleName}：${error.message}")
            runCatching { output.delete() }
            null
        }
    }

    private fun isJpeg(file: File): Boolean = file.inputStream().use { it.read() == 0xFF && it.read() == 0xD8 }

    /**
     * 统计视频总帧数。
     *
     * 优先用 MediaMetadataRetriever 的 FRAME_COUNT（API 28+，快速准确）；
     * 失败或旧系统回退 MediaExtractor 逐样本计数（含 B 帧时按 sample 数近似）。
     */
    private fun countVideoFrames(file: File): Int {
        runCatching {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(file.absolutePath)
                // METADATA_KEY_VIDEO_FRAME_COUNT 常量值为 24（API 28+）；用字符串规避低版本 NoSuchFieldError。
                val count = retriever.extractMetadata(24)?.toIntOrNull()
                if (count != null && count > 0) return count
            } finally {
                retriever.release()
            }
        }
        return countVideoFramesByExtractor(file)
    }

    private fun countVideoFramesByExtractor(file: File): Int {
        val extractor = MediaExtractor()
        try {
            file.inputStream().use { source -> extractor.setDataSource(source.fd) }
            var videoIndex = -1
            for (index in 0 until extractor.trackCount) {
                val mime = extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) { videoIndex = index; break }
            }
            if (videoIndex < 0) return 0
            extractor.selectTrack(videoIndex)
            var frames = 0
            while (true) {
                if (extractor.sampleTime < 0) break
                frames++
                if (frames > 100000) break
                if (!extractor.advance()) break
            }
            return frames
        } catch (error: Exception) {
            KLogCat.tagI(TAG, "帧数统计失败：${error.javaClass.simpleName}")
            return 0
        } finally {
            runCatching { extractor.release() }
        }
    }
}
