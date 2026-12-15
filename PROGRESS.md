# PhotoEdit — Development Progress

> Historical milestones (`v0.2–v0.9.37`, including early grid splitter, offline dress-change video beta, persistent debug signing, and later-removed Groq/OpenRouter/Horde/Venice/pose prototypes) are archived in Git history (`git log`). Current authoritative specification lives in `PROJECT.md` and `UI_DESIGN.md`.

## 2026-11-25 — Remove legacy integrations, tracked APKs, Venice, and pose tools
- Removed hidden Groq/OpenRouter chat and Cloudflare-image/Horde/Runware/Venice adapters, pose/outfit/camera/random presets, and tracked APK binaries; switched APK distribution to versioned Actions artifacts only (`contents: read`, 30-day retention, persistent debug signing).
- Added `.agents/skills/photoedit-ui/SKILL.md`, four Material 3 bottom destinations (拆分 / AI 图片 / 助手 / 变装), and Alipay/WeChat Pay API top-up verification rule for future paid providers.
- Removed retired APIPod DeepSeek Flash preset with saved-selection fallback to `grok-4.5`.

## 2026-11-25 — UncensoredLLM provider & novel workflow (v0.9.38–v0.9.39)
- Added UncensoredLLM chat provider (`uncensoredllm_chat_private` encrypted key, fixed HTTPS Chat Completions, custom model ID support).
- Added `提示词 / 聊天 / 小说` modes to Assistant, app-private persistent `小说设定` / `累计前情总结`, explicit `总结本章` request, editable save drafts, 8192-token novel output request, and `finish_reason=length` continuation preservation.
- Full CI tests/lint/build/signature/artifact upload verified through `v0.9.39` (`code 51`).

## 2026-11-26 — Assistant layout, platform-grouped settings & comparison presets (v0.9.40–v0.9.41)
- Compacted Assistant composer into a single input/send row, added expandable model-fee disclosure, grouped Model/API settings by platform overview -> platform detail, and separated APIPod HTTP 503 model-routing errors from generic failures.
- Updated UncensoredLLM presets to five comparison models (`glm-5.3-uncensored` default, `glm-5.3-abliterated`, `deepseek-v4-pro-uncensored`, `gemma-4-31b-queen`, `glm-5.3-flash-abliterated`) with per-model catalog price estimates and saved-selection restoration tests.
- Full CI build verified for `v0.9.41` (`code 53`).

## 2026-12-15 — Compact AI image layout, concurrent task cards & doc cleanup (v0.9.42–v0.9.43)
- Redesigned `AiScreen` with a compact single-row bottom composer (`+` reference picker, bounded input, Generate), single model/indicative-cost summary line, optional slim reference strip (max 42% viewport height), and larger in-feed previews (up to 460dp, tap for fullscreen zoom).
- Added same-page concurrent APIPod image task cards in `AiViewModel` and `AiScreen` (`ApiPodRules.MAX_CONCURRENT_TASKS = 4`). Each task keeps its own `ApiPodOperation` idempotency handle and coroutine; submitting clears the composer without auto-attaching completed results as the next reference. Each card supports explicit “继续编辑”, independent manual gallery save with saved status, prompt reuse, removal, and stop/resume/confirmed-abandon recovery. Updated `GenerationForegroundService` active-task counting and `MainActivity` per-task save/prompt handoff.
- Audited repository source/resources (no dead Kotlin files, unused drawables, or removed-provider leftovers found) and cleaned superseded/contradictory historical content across `PROJECT.md`, `PROGRESS.md`, `docs/APIPOD.md`, `docs/SIGNING.md`, and `README.md`.
- Affected files: `domain/ApiPodRules.kt`, `processing/GenerationForegroundService.kt`, `viewmodel/AiViewModel.kt`, `ui/screens/AiScreen.kt`, `MainActivity.kt`, `UI_DESIGN.md`, `PROJECT.md`, `PROGRESS.md`, `README.md`, `docs/APIPOD.md`, `docs/SIGNING.md`.
- Verification: existing domain tests preserved without adding mechanical tests; full CI build requested for `v0.9.43` (`versionCode 55`). Device layout/keyboard checks and live APIPod concurrency behavior remain to be tested on-device.

## 2026-12-15 — Add APIPod Seedream 5.5 Spicy route and 1-tap model switcher
- Added `ApiPodImageRoute` in `domain/ApiPodRules.kt` with three selectable routes: `Z-Image / Qwen Spicy` (default), `Z-Image Pro / Qwen Spicy` (migrated automatically from legacy `apipod_pro`), and `Seedream 5.5 Spicy（1K）` (`seedream-5.5-spicy` for text-to-image, `seedream-5.5-spicy-edit` for single-reference editing).
- Updated `ApiPodClient.prepare` to send verified Seedream 5.5 Spicy request fields (`resolution = "1K"`, `aspect_ratio = "1:1"` for text-to-image, `image_urls` + `resolution = "1K"` for editing, omitting `prompt_extend`) while preserving existing Z-Image/Qwen payloads.
- Optimized model selection UX in `AiScreen`: added a 1-tap `换模型 ▾` trigger on the compact composer summary line opening a readable single-choice `RadioButton` dialog (displaying text/edit model IDs and indicative prices), and replaced the old Pro checkbox in Settings with the same shared route selector. Switching routes only affects new tasks and does not disturb running tasks.
- Updated `ApiPodRulesTest`, `PROJECT.md`, `README.md`, and `docs/APIPOD.md`. Local compilation/tests, on-device layout, and live Seedream 5.5 Spicy Key/channel availability remain unverified until an explicitly requested full APK build and device test.
