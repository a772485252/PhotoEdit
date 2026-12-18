# PhotoEdit — Project Specification

## Purpose & Platform Strategy
- A native Android application (Kotlin + Jetpack Compose + Material 3) for offline photo/short-video preparation and optional cloud AI image/text workflows. No WebView wrapper.
- Minimum SDK 26 (Android 8.0), compile/target SDK 35, application ID `com.photoedit.app`.
- Lightweight single-module MVVM structure (`ui/screens`, `ui/components`, `ui/theme`, `viewmodel`, `domain`, `processing`, `ai`). Keep processing parameters and domain rules separate from Android UI/Activity APIs so a future native iOS app can reuse them.
- Source version: `0.9.44` / `versionCode 56` (previous successful build: `v0.9.43` / `versionCode 55`).

## Active Features (Four Bottom Destinations)
1. **图片拆分 (Split — Offline)**
   - Equal-size grid splitting (`2x2`, `3x3`, `4x4`), centered remainder crop to preserve aspect ratio and identical tile dimensions, numbered left-to-right / top-to-bottom.
   - EXIF rotation/mirror normalization, bounded power-of-two decode (~8MP / max 4096px), manual PNG export to `Pictures/PhotoEdit` via MediaStore (`WRITE_EXTERNAL_STORAGE` requested on Android 8–9 only).
2. **AI 图片 (APIPod)**
   - Sole active image provider: APIPod with three selectable Spicy routes (`ApiPodImageRoute`), switchable in 1 tap from the composer (`换模型 ▾`) or inside Settings:
     - `Z-Image / Qwen Spicy` (default): `z-image-spicy` (`$0.015`) / `qwen-image-edit-spicy` (`$0.04`).
     - `Z-Image Pro / Qwen Spicy`: `z-image-spicy-pro` (`$0.025`) / `qwen-image-edit-spicy` (`$0.04`).
     - `Seedream 5.5 Spicy（1K）`: `seedream-5.5-spicy` (`$0.02`) / `seedream-5.5-spicy-edit` (`$0.028` for 1K single reference, sending `resolution = "1K"`).
     - Public prices are indicative; actual charges follow platform settlement (`usage.cost` shown when returned). Legacy `apipod_pro` preference migrates automatically to `Z_IMAGE_PRO_QWEN`.
   - Async `POST /v1/images/generations` with per-operation `Idempotency-Key` + `GET /v1/images/status/{id}` polling; no automatic POST retries or provider failover.
   - Compact single-row bottom composer (`+` reference button + bounded input + Generate) and larger in-feed previews (up to `460dp`, tap for fullscreen pinch-to-zoom).
   - Same-page concurrent task cards (`ApiPodRules.MAX_CONCURRENT_TASKS = 4`). Submitting appends an independent `ImageTask` and immediately clears the composer for the next prompt/reference; completed results are never silently attached as the next reference (explicit “继续编辑” required).
   - Each card supports independent manual gallery save, fullscreen zoom, prompt reuse, removal, and for running/pending tasks: “停止本机等待”, “继续查询” (reusing retained `ApiPodOperation`), and confirmed “结束本地跟踪…” (does not cancel/refund platform task). Key edits stay locked while any task is running or pending.
   - `GenerationForegroundService` tracks active task counts and holds a bounded 30-minute partial wake lock so screen-off continuation stays active until all running image tasks finish; task state remains session-memory only.
   - Reference PNG is scaled to max 1024px longest edge; result downloads never forward API credentials, disallow redirects and private/local addresses, and bound decoded dimensions. See [docs/APIPOD.md](docs/APIPOD.md).
3. **助手 (Prompt / Chat / Novel)**
   - Three modes: `提示词` (editable custom system prompt persisted locally, one-tap “带入生图” into AI 图片 even while background image tasks run), `聊天`, and `小说`.
   - Novel workflow: two app-private persistent local text fields (小说设定 / 累计前情总结) survive restarts and chapter/mode/model switches; current chat transcript is session-only. Novel requests send saved setup + cumulative summary once plus full current chapter history (up to 8192 output tokens requested; actual capacity is provider-dependent). “总结本章” explicitly sends one summary request; “存为设定” / “存为前情” open editable drafts before saving.
   - Visible chat providers & presets (custom model IDs supported under advanced settings):
     - **Cloudflare Workers AI**: `@cf/zai-org/glm-4.7-flash` (uses `cloudflare_private` encrypted credential store).
     - **APIPod**: `grok-4.5`, `grok-4.6` (shares `apipod_private` encrypted key with image generation; classifies HTTP 503 `model_not_found` / no-channel routing errors separately).
     - **UncensoredLLM**: `glm-5.3-uncensored` (default), `glm-5.3-abliterated`, `deepseek-v4-pro-uncensored`, `gemma-4-31b-queen`, `glm-5.3-flash-abliterated` (uses `uncensoredllm_chat_private` encrypted key; public catalog prices checked 2026-11-26 shown as estimates; Alipay/WeChat Pay API funding documented, live behavior unverified).
   - `PromptGenerationForegroundService` provides screen-off continuation for active chat/novel sends. No automatic retries or cross-provider failover.
4. **合成视频 (Offline Montage)**
   - Select and reorder 2–30 photos for an 8/12/15s montage. DressChangePlanner controls photo timing, DressChangeMotion and DressChangeFrameRenderer render 720×1280 at 30 fps, and MediaCodec encodes H.264. Preview the MP4 and manually save it to Movies/PhotoEdit.
   - Videos are silent by default. The system document picker adds optional local audio. DressChangeMusic decodes a bounded segment from the selected start second, and DressChangeAudioMuxer loops short clips and encodes AAC. Removing music restores silent output. No bundled soundtrack or online music importer.

## Independent companion app
- MusicDownloader/ is a standalone Gradle project for 音乐下载, package com.musicdownloader.app, ARM64 only. It is excluded from the PhotoEdit build. Its optional YouTube workflow runs yt-dlp and FFmpeg on the phone, saving MP3 files through MediaStore. PhotoEdit only reads files selected by the user. Douyin has no active implementation.
- The separate music-downloader-apk.yml workflow is manual only. It uses its own app version, the existing fixed signing identity and a separate MusicDownloader artifact. Full mode runs tests and lint, quick mode skips both. Verify device compatibility and actual APK sizes after a requested build.

## Security, Privacy & Provider Selection
- Credentials are entered on-device and stored locally with Android Keystore AES-GCM encryption in provider-isolated SharedPreferences namespaces; never commit keys, account identifiers, personal data, or signing material to source or docs.
- Future paid-provider recommendations or integrations require current official verification of API balance top-up via Alipay or WeChat Pay (website subscriptions do not count). Free/no-top-up providers are exempt.

## UI, Testing & Release Rules
- **UI**: Follow [.agents/skills/photoedit-ui/SKILL.md](.agents/skills/photoedit-ui/SKILL.md) and [UI_DESIGN.md](UI_DESIGN.md) proportionally for every UI change. Phone-first, Material 3, keyboard-aware, truthful pricing/states, no unsupported promises.
- **Proportionate changes & tests**: Keep changes strictly scoped; retain existing focused JUnit domain tests (`app/src/test`) for model/provider/key/prompt/price/routing/error/grid/video-planner rules. Do not add mechanical tests, UI snapshot suites, or broad mocks.
- **Signing & APK distribution**: Persistent personal debug signing via Actions secret `PHOTOEDIT_DEBUG_KEYSTORE_BASE64` (see [docs/SIGNING.md](docs/SIGNING.md)). Never commit APK/AAB binaries. APK builds are triggered only on explicit user request (`workflow_dispatch` or `build-trigger.txt`), upload versioned Actions artifacts (`PhotoEdit-v<versionName>-apk`, 30-day retention, `contents: read`), and support `quick` (assembleDebug) and `full` (`testDebugUnitTest` + `lintDebug` + `assembleDebug`) modes with signature verification.
- **Versioning**: Every pushed batch increments `versionName` and `versionCode` in `app/build.gradle.kts` and syncs `.github/workflows/android-apk.yml`.
- **Documentation & build reporting**: Follow [AGENTS.md](AGENTS.md) rules 6–13 and 19 (build-only requests report version and overall Actions status; download links only when explicitly requested; pure bug fixes exempt from doc updates).
