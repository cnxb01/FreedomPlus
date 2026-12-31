# FreedomPlus：抖音功能增强模块

FreedomPlus 是适用于 **Android 主抖音**的开源功能增强模块，基于 **Xposed**，以 **Root + LSPosed** 环境为安装与适配基准。可在抖音内保存视频、图文图片和背景音乐，精简界面，调整清爽模式、沉浸式播放与手势，也可将选定媒体上传到自己的 WebDAV 服务器。

本项目 fork 自 `hsien926/FreedomPlus` 并二次修改维护（该上游又基于 `xiaodesetingyongzhanghao/FreedomPlus` 二次修改），保留原项目来源与 GPL-3.0 许可，详见[来源与许可说明](NOTICE.md)。

[![最低 Android 7.0](https://img.shields.io/badge/Android-7.0%2B-green)](#适配版本)
[![GPL-3.0 开源许可](https://img.shields.io/badge/license-GPL--3.0-blue)](LICENSE)

## 主要用途

- **媒体下载**：保存当前作品的视频、图文图片或背景音乐，支持无水印图片地址、自定义文件名、按创作者建目录；下载弹窗可复制作品文案。
- **评论区保存**：保存评论区图片、视频、GIF 动图与实况图（动态照片）。
- **界面精简**：调整顶部导航、视频控件、右侧控件和底部导航透明度；清爽模式、沉浸式播放与手势自定义。
- **播放增强**：自动连播、双击评论/点赞、视频时长提示、作品发布时间与属地查看。
- **长按菜单**：视频上下半屏长按可分别配置插件菜单、模块设置、原生菜单或禁用。
- **WebDAV 上传**：将已保存的视频、图片或背景音乐上传到自建 WebDAV 服务器。
- **其他**：广告链路处理、内容过滤（实验）、定时退出、高刷新率（实验）。

## 适配版本

| 项目 | 适配范围 |
|---|---|
| 安装基准 | Root + LSPosed、64 位主抖音 `com.ss.android.ugc.aweme` |
| 最低 Android 版本 | Android 7.0 / API 24 |
| **本 fork 已验证抖音版本** | **仅抖音 41.3.0**（用户提供的版本） |
| 其他版本 | 31.7.1、38.6.0、40.6.0、40.8.0 等为上游 hsien926 的验证记录，本 fork 未逐一验证，**请自行测试** |
| 抖音极速版、火山版 | 保留加载规则，未完成完整验证 |

## 安装与启用

1. 下载并安装正式 APK。同签名旧版可直接覆盖、保留配置。
2. 在 LSPosed 启用 FreedomPlus，作用域勾选**主抖音** `com.ss.android.ugc.aweme`。
3. 打开一次 FreedomPlus，授予保存媒体所需的文件或存储权限。
4. 在系统应用管理或 LSPosed **强制停止抖音，再重新打开**（划掉最近任务不等于强制停止）。
5. 在首页视频的**上半屏中间长按**打开插件菜单，再选模块设置。

## 问题反馈

确认适配范围后，可在 [GitHub 问题反馈区](https://github.com/cnxb01/FreedomPlus/issues)报告问题。请列出 FreedomPlus 版本、设备与 Android 版本、抖音版本、LSPosed 作用域、相关开关与复现步骤。

## 来源与许可

本项目采用 [GPL-3.0](LICENSE)。本项目 fork 自 [hsien926/FreedomPlus](https://github.com/hsien926/FreedomPlus)，其上又继承自 `xiaodesetingyongzhanghao/FreedomPlus`；感谢这些上游及 [DexKit](https://github.com/LuckyPray/DexKit)、[MMKV](https://github.com/Tencent/MMKV)、[Xpler](https://github.com/ThatWorld/xpler)、[ktutils](https://github.com/GangJust/ktutils) 的维护者。源码谱系、修改范围与各依赖许可见[完整来源说明](NOTICE.md)。

本 fork 在原作者基础上新增的修改及实现思路见 [FORK_CHANGES.md](FORK_CHANGES.md)。
