# 音乐下载

独立的原生 Android 应用，支持 Android 8.0 及以上的 ARM64 设备。无需安装 PhotoEdit。

1. 粘贴有权下载的 YouTube 单个视频或 Shorts 链接，点击「下载并保存 MP3」。
2. 保持应用打开。程序联网获取音轨，在手机上用 FFmpeg 转换为 192 kbps MP3。下载可取消，保存失败时可在当前页面重试保存。
3. Android 10 及以上默认保存到系统音乐库的 `Music/音乐下载`，旧版系统需要存储权限。保存后可用手机播放器打开。
4. 如需配乐，在 PhotoEdit 的「合成视频」中选择本地音乐。两个应用不共享私有缓存。

当前不支持抖音、直播和需要登录的内容。视频访问权限、网络状况与平台接口变动都可能导致下载失败。

## 构建

本目录是独立 Gradle 工程，应用 ID 为 `com.musicdownloader.app`。使用 JDK 17、Gradle 8.9、Android SDK 35。仅在明确要求时手动运行 MusicDownloader Android APK 工作流。默认 full 模式包含单元测试、lint 和打包，quick 模式只打包。两种模式都校验固定签名并上传版本化产物。
