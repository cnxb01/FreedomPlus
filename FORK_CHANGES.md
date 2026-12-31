# FORK 改动记录

本文件记录 `cnxb01/FreedomPlus`（fork 自 `hsien926/FreedomPlus`）从 fork 点（合并上游 PR #23 之后，`118fea2`）到最新版本的全部新增改动、实现与思路。

上游原作者 `hsien926/FreedomPlus` 的功能介绍与适配版本见 [README.md](README.md) 与 [NOTICE.md](NOTICE.md)。

---

## 改动总览

| 序号 | 改动 | 提交 | 说明 |
|---|---|---|---|
| 1 | 修复下载「未获取到基本信息」 | `66871e8`、`7887b7b` | 抖音 41.x 不再调用 `getAweme()`，改用 `bind(Aweme)` 提取作品信息 |
| 2 | 修复长按区域拦截失效 | `32ca49b` | 长按接口多实现导致 DexKit 落空，改为无条件 CANCEL + 字段唯一匹配 |
| 3 | fork 构建 workflow | `7a6b243`（后被 `5d51cb7` 移除） | 初期为 fork 仓库单独加 debug 构建，后统一回 `build.yml` |
| 4 | 合并上游 PR #23 | `c197474` | 评论保存 / 顶部标签页的旧版宿主结构兼容 |
| 5 | 图文动图组装为动态照片 + 固定签名 | `5d51cb7` | 实现 live photo 下载组装，兼容荣耀/华为相册；固定 PKCS12 签名 |
| 6 | 实况图识别改用 `livePhotoType`/`clipType` | `b2400cc` | 修正动图判断标识，避免部分实况图 `video` 为空被误判为静态图 |
| 7 | 实况图默认组装、不再依赖开关 | `ab6172c` | 动图默认组装成动态照片，`isLivePhotoVideo` 仅控制失败回退 |

---

## 1. 修复下载「未获取到基本信息」

### 问题现象

在抖音 41.3.0 使用下载功能时提示「未获取到基本信息」，无法下载。

### 根因

抖音 41.x 起，宿主内部**不再调用** `VideoViewHolder.getAweme()` 方法（改为直接访问字段）。原模块通过 `@OnAfter("getAweme")` hook 缓存当前作品信息（`HVideoViewHolder.aweme`），该方法不再被触发，导致 `aweme` 恒为 `null`，下载入口拿不到作品数据。

### 实现

- 在 `HVideoViewHolder.kt` 的 `@OnAfter("bind")` 中，从 `bind(Aweme)` 的**第一个参数**提取作品信息（`bind` 每次绑定视频数据时必然被调用）：

  ```kotlin
  @OnAfter("bind")
  fun bindAfter(params: MethodParam) {
      hookBlockRunning(params) {
          val boundAweme = params.args.firstOrNull() as? Aweme
          if (boundAweme != null) {
              HVideoViewHolder.aweme = boundAweme
          }
          refreshOptionBar(params)
      }
  }
  ```

- `HMainActivity` 保留 `currentAweme` 作为兜底来源。

### 涉及文件

- `core/src/main/java/io/github/fplus/core/hook/HVideoViewHolder.kt`
- `core/src/main/java/io/github/fplus/core/hook/HMainActivity.kt`

---

## 2. 修复长按区域拦截失效与原生菜单双弹

### 问题现象

清爽模式关闭、设置「长按下半屏=禁用、上半屏=插件菜单面板」时：

- 长按下半屏仍弹出抖音原生菜单；
- 长按上半屏弹出「原生菜单 + 2 个重叠的插件面板」。

### 根因

抖音 41.3.0 起，长按监听接口 `X.11ah` 被**大量类实现**，模块用 DexKit 的 `singleOrNull()` 定位唯一长按监听类时**匹配落空**，导致 `setResultVoid()` 拦截失效；同时 CANCEL 兜底逻辑被 `hookedListenerClasses.isEmpty()` 条件卡住，无法执行。

### 实现

- **无条件 CANCEL**：只要本次长按需要接管（插件菜单/模块设置）或禁用，就发送 `ACTION_CANCEL` 取消宿主原生定时器，不再依赖长按监听类是否命中。
- **新增「持有 LongPressLayout 字段」唯一匹配**：在 DexKit 之外，按「字段类型是长按监听接口且含 `(float,float)->void` 回调」从 View 字段动态定位并挂接长按监听类，解决 `singleOrNull` 落空问题。

  ```kotlin
  if (LongPressPolicy.shouldBlockNative(action)) {
      sendSyntheticCancel(view, state)
  }
  ```

### 涉及文件

- `core/src/main/java/io/github/fplus/core/hook/HLongPressLayout.kt`
- `core/src/main/java/io/github/fplus/core/helper/DexkitBuilder.kt`

---

## 3. 合并上游 PR #23

### 内容

合并上游 `hsien926/FreedomPlus` 的 PR #23，带来**旧版宿主的评论保存与顶部标签页结构兼容**：

- 新增 `CommentBrowserSnapshot`、`EmojiSceneResolver`、`TopTabCompatibility` 三个兼容 helper；
- `HCommentFeedFragment`、`HEmojiDetailDialogNew`、`HMainActivity` 增加旧版结构识别与回退；
- 配套新增三个单元测试。

### 说明

本次合并为直接跟进上游修复，未改动其实现，仅保留本地已做的下载与长按修复。

---

## 4. 图文动图（live photo）下载组装为动态照片

### 需求背景

用户反馈：抖音图文里存在「动态图 / 实况图（live photo）」，下载时被当成普通静态图，下载下来是单张静态图。期望：当图片实际是动图 live 时，以**动态照片**形式组装下载。

### 根因（识别错误）

抖音 41.3.0 判断一张图是否是动图，主标识是 **`ImageUrlStruct.livePhotoType == 1`**（反编译 `X.C1Y7F.LIZIZ()`：`livePhotoType != 1` 则返回非动图），以及 **`clipType ∈ {1,3,4,5}`**（`X.C1Y94.LJIIJJI()`），而**不是** `video != null`。

部分实况图的 `video` 字段为空，用 `video != null` 判断会误判成静态图。

### 实现

**识别**（`AwemeExt.kt` 新增 `isLivePhoto()`）：

```kotlin
fun ImageUrlStruct.isLivePhoto(): Boolean {
    return livePhotoType == 1 || clipType == 1 || clipType == 3 || clipType == 4 || clipType == 5
}
```

**下载**（`DownloadLogic.kt`）：

- 动图判断从 `image.video != null` 改为 `image.isLivePhoto() || image.video != null`；
- 实况图**默认组装成动态照片**，不再受 `isLivePhotoVideo` 开关门控（该开关降级为「组装失败时是否额外回退保存独立 mp4」）。

**组装**（新增 `MotionPhotoAssembler.kt` + `MotionPhotoJpeg.kt`）：

1. 下载静态图（HEIC/VVIC 就地转 JPEG）与动图视频（MP4）；
2. `MotionPhotoJpeg.write()` 封装为 **Google Motion Photo**（JPEG + XMP + MP4），兼容 Google Pixel / 小米 / OPPO 相册；
3. `appendHonorTail()` 在文件末尾追加**荣耀/华为 60 字节 `LIVE_` 尾标**，兼容荣耀 MagicOS / 华为 HarmonyOS 相册（荣耀相册不读 XMP，只认文件末尾 60 字节尾标）。

荣耀/华为尾标格式（来源 `LengxiQwQ/live-photo-box` 的 `HuaweiMovingPhotoProtocol`）：

```
[+0..+5]   "v6_f{XX}"        封面帧号
[+20..+27] "{PPP}:{QQQQ}"    封面帧:总帧数
[+40..+51] "LIVE_{NNNN}"     MP4 大小 + 20
其余字节用 ASCII 空格(0x20)填充
```

总帧数用 `MediaMetadataRetriever.extractMetadata(24)` 统计，失败回退 `MediaExtractor` 逐样本计数。

**回退策略**：组装失败时不中断整批下载，回退为「静态图」或「静态图 + 独立视频」分开保存（是否保存独立视频由 `isLivePhotoVideo` 开关决定）。

### 涉及文件

- `aweme/src/main/java/com/ss/ugc/aweme/ImageUrlStruct.java`（新增 `livePhotoType`/`clipType`/`imgDuration` 字段）
- `core/src/main/java/io/github/fplus/core/hook/logic/AwemeExt.kt`
- `core/src/main/java/io/github/fplus/core/hook/logic/DownloadLogic.kt`
- `core/src/main/java/io/github/fplus/core/hook/logic/MotionPhotoAssembler.kt`（新增）
- `core/src/main/java/io/github/fplus/core/helper/MotionPhotoJpeg.kt`（新增）

---

## 5. 固定签名

### 需求

每次 CI 编译出的 APK 签名保持一致，可**覆盖安装**旧版本，无需卸载重装。

### 实现

- 生成固定 keystore `freedom-release.p12`（**PKCS12** 格式，口令 `freedomplus`，别名 `freedom`）；
- `app/build.gradle` 显式声明 `storeType "PKCS12"`，避免 AGP 按 `.jks` 扩展名误判为旧式 JKS；
- 将 keystore 以 Base64 加密写入 GitHub Actions 的 4 个 Secrets（`KEYSTORE_BASE64` / `KEYSTORE_STORE_PASSWORD` / `KEYSTORE_KEY_ALIAS` / `KEYSTORE_KEY_PASSWORD`），CI 通过 `tools/release_checks.py restore-signing` 恢复并签 release APK；
- 证书 SHA-256 固定为 `c66b8e038703c96957105f0f812de6bf2456374ece240505052c757df703af0f`。

### 凭证保管

- 固定签名 keystore 与 GitHub token 一起保存在资料库文档《GitHub token》中（不入库、不进 `.gitignore` 之外）；
- `keystore/` 目录已加入 `.gitignore`，防止密钥泄露。

### 涉及文件

- `app/build.gradle`
- `.gitignore`
- `.github/workflows/build.yml`、`.github/workflows/release.yml`
- `tools/release_checks.py`

---

## 6. 构建流程简化

### 需求

编译时只编译产出 APK 的模块（app，其依赖 `core`/`webdav`/`ktutils` 自动编译），不跑 JVM 单元测试、Python 回归与 debug APK 编译，加快编译。

### 实现

`.github/workflows/build.yml` 简化为：

- 恢复固定 keystore → `./gradlew :app:assembleRelease`（仅编译 release APK）→ 上传签名 APK；
- 移除 `:core:testDebugUnitTest` / `:core:testReleaseUnitTest` / `:app:assembleDebug` 及 Python 回归、APK 校验步骤。

---

## 说明

- 本 fork 的所有改动均基于抖音 41.3.0 反编译与真机（荣耀）验证；
- 实况图下载组装后的动态照片能否被荣耀相册识别为动态照片并长按播放，需真机进一步验证；
- 若仍有异常，需加诊断日志抓取真机 `livePhotoType`/`clipType`/`video` 实际值以精准定位。
