# PhotoEdit

原生 Android 图片处理与短视频素材工具，使用 Kotlin、Jetpack Compose 和 Android Bitmap/Canvas。图片拆分和视频合成在本机执行。AI 功能需要联网和相应平台凭据。

## 当前功能

- 图片拆分：等尺寸宫格预览、PNG 相册导出；大图按安全处理尺寸采样。
- AI 图片：APIPod，支持文字生图、单张参考图编辑与同页并发多任务（最多 4 个），结果手动保存到相册。
- 助手：提示词扩写（自定义规则、带入生图页）、普通聊天、小说模式（设定与累计前情总结）。
- 合成视频支持多图排序、运镜、MP4 预览与手动保存。默认静音，可选择本地音乐，设置起播秒数，片段不足时自动循环。

[音乐下载](MusicDownloader/README.md) 是独立安装的 ARM64 安卓应用。用它将有权下载的音频保存到手机音乐库后，在 PhotoEdit 的「合成视频」中点「选择本地音乐」即可。

## 当前模型

| 功能 | 平台 | 预设模型 ID |
| --- | --- | --- |
| 聊天 | Cloudflare Workers AI | @cf/zai-org/glm-4.7-flash |
| 聊天 | APIPod | grok-4.5、grok-4.6 |
| 聊天 | UncensoredLLM | GLM 5.3 Uncensored / Abliterated、DeepSeek V4 Pro Uncensored、Gemma 4 31B Queen、GLM 5.3 Flash Abliterated |
| 生图 | APIPod | z-image-spicy / z-image-spicy-pro + qwen-image-edit-spicy；Seedream 5.5 Spicy（seedream-5.5-spicy / seedream-5.5-spicy-edit，1K） |

聊天保留自定义模型 ID；是否可调用以平台与账号权限为准。APIPod 聊天和生图共用其加密保存的 Key；Cloudflare 聊天保留原有加密凭据。不要将 Key、Token 或个人账户数据提交仓库。

## 试用 UncensoredLLM

打开“助手” → 设置 → 选择 UncensoredLLM → 注册并创建自己的 API Key → 在手机填写并保存 → 返回生成提示词或聊天。Key 单独加密保存，不与其他平台共用，不要发到聊天或提交仓库。预设为平台提供的 GLM 5.3 Uncensored 版本，不是智谱官方直连接口；仍受平台规则约束。原 Flash 预设升级后使用新预设，沿用原 Key；其他自定义模型 ID 保留。2026-11-26 核对公开价：输入 $0.3243、输出 $0.9729 / 百万 Token，实际价格和额度以服务商控制台为准；实际输出表现未验证，没有自动重试或付费回退。

## 模型服务选择规则

后续付费模型服务须先核实 API 充值支持支付宝或微信支付中的至少一种；网页会员支付不等于 API 充值支持。支付方式未确认时不作为可直接使用的付费方案推荐。免费且无需充值的方案可另行评估。

## 获取 APK

APK 不保存在源码仓库中。明确请求构建后，进入 [GitHub Actions](https://github.com/a772485252/PhotoEdit/actions)，打开成功的 Android APK 运行，在 Artifacts 下载 PhotoEdit-v<版本>-apk，解压得到 PhotoEdit-v<版本>.apk。下载需要 GitHub 访问权限，构建产物保留 30 天。

构建仅通过手动触发或专用 build-trigger.txt 触发；普通源码提交不构建 APK。Quick 模式仅编译打包，Full 模式执行单元测试、Lint 和打包，两者均校验固定签名后上传。源码同步不会下载 APK。

Android 8.0+。当前为 debug 测试包；构建通过不代表真实 API 或真机行为已验证。开发与交接信息见 [PROJECT.md](PROJECT.md)、[PROGRESS.md](PROGRESS.md)、[AGENTS.md](AGENTS.md)。
