package com.ss.ugc.aweme;

import com.ss.android.ugc.aweme.feed.model.Video;

import java.util.List;

public class ImageUrlStruct {
    public List<String> downloadUrlList;

    public List<String> watermarkFreeDownloadUrlList;

    public List<String> maskUrlList;

    public String uri;

    public List<String> urlList;

    public Video video;

    public int width;

    public int height;

    public int index;

    // 抖音 41.x：判断图文动图（live photo）用 livePhotoType == 1，而非 video != null。
    // clipType ∈ {1,3,4,5} 表示该 clip 是动图/视频片段。
    public int livePhotoType;

    public int clipType;

    public long imgDuration;
}
