# PhotoEdit — Project Specification

## Current authoritative state — 2026-12-15
- AI image screen uses a compact single-row bottom composer (`+` reference picker + bounded input + Generate, bounded to 42% height) and larger in-feed previews (up to 460dp, tap for fullscreen zoom) to prioritize the main image viewport.
- AI image generation supports same-page concurrent task cards (up to `ApiPodRules.MAX_CONCURRENT_TASKS = 4` active running tasks). Each submission creates an independent `ImageTask` with its own `ApiPodOperation` idempotency handle and coroutine, then clears the composer so the user can immediately choose another reference and prompt. Completed results are never silently attached as the next reference; users explicitly tap “继续编辑” on any completed card. Every completed card supports independent manual gallery save, fullscreen zoom, prompt reuse and removal; running/pending cards keep independent stop-wait, resume-query and confirmed abandon-tracking actions. `GenerationForegroundService` tracks active task counts so screen-off continuation remains active until all running image tasks finish. Clearing finished tasks preserves running/pending operations; key editing remains locked while tasks are running or pending. Prompt Assistant can send prompts into the AI image composer even while background image tasks are running. Device layout, live APIPod concurrency limits and compilation/CI remain pending until an explicitly requested build.
- Assistant layout prioritizes conversation space: model fees and novel tools expand on demand, input and send share one compact row, and status/errors scroll with the conversation. Model/API settings now start with a platform overview and open a separate platform configuration view. Explicit switch-and-configure actions preserve the existing new-conversation behavior; preset models are directly selectable by readable name. Optional custom model IDs are under advanced settings with explanations distinct from credentials/account IDs. Native full-window settings retain fixed navigation and scroll/keyboard handling. UI skill and UI_DESIGN.md record the source-backed grouping/disclosure principles. Device layout/font-scale verification remains pending.
- APIPod model-routing errors (including HTTP 503 with model_not_found) now explain that the selected model has no available channel for the current Key's accessible groups. Users can open settings to check model choice and consult the platform for Key groups/channel status. Ordinary service failures keep generic handling; no automatic retries/model changes or new paid calls. This does not establish live Grok availability or restore a provider-side channel.
- Build-only requests: check only the matching Actions run overall status and report version plus success/failure. Do not inspect individual successful task logs, add build-result project records or offer download links. Inspect relevant errors on failure. Keep CI checks enabled; verify artifact/run metadata only when a download link is explicitly requested. Documentation follows AGENTS.md rule 7: pure bug fixes are exempt; edit requested operating rules directly without duplicate progress records.
- Latest verified APK: v0.9.39 / versionCode 51, full CI tests/lint/build/signature/artifact upload passed. Device and live API validation remain pending. New-code APK releases require a previously unused versionName and increasing versionCode; sync workflow titles/defaults and artifact names before building.
- Assistant now offers prompt / chat / novel modes. Novel workflow: discuss the theme, save novel setup, write a chapter, explicitly request a cumulative summary, review/save it and clear the chapter conversation before continuing. Two app-private local text fields persist across restarts; current chat remains session-only. No automatic summary requests or automatic note replacement.
- Novel requests include saved setup + cumulative summary once in the system message, plus the full current chapter conversation and request. Novel input/history bypass the legacy 2000-character / 3-turn / 6000-character trimming rules; actual context capacity remains provider/model dependent. Clearing chapter, changing mode/provider/model preserves saved notes. Saving notes also preserves current chat and input drafts.
- Novel mode requests an 8192-token output budget (provider acceptance and live completion behavior unverified). Other modes retain their existing output request settings. Replies are no longer silently clipped at 8000 characters; Chat Completions length-limit responses preserve returned text and show a continuation hint. Cloudflare responses do not supply a checked finish reason in the current adapter.
- “总结本章” explicitly sends one model request using the agreed cumulative-summary instruction and preserves any unsent composer draft. Response actions “存为设定” / “存为前情” open an editable draft; only Save replaces local notes. Summarizing may incur the selected provider/model cost; no automatic retry.
- Agent work follows AGENTS.md token/tool efficiency rules: reuse unchanged context and verified evidence, use targeted reads and concise outputs, scope checks to the change and poll CI at reasonable intervals; retain required correctness/privacy/build verification.
- All UI changes follow the project-local skill .agents/skills/photoedit-ui/SKILL.md and UI_DESIGN.md. Use proportionate boundary checks and critical domain tests; do not add speculative defensive layers or tests for reversible layout/text changes.
- Current UI uses four fixed bottom destinations, keyboard-aware chat/image composers and bounded task action areas. Photo ordering and video previews scroll within content. Native Compose architecture is retained; chat presets do not guarantee account-specific channel availability.
- Pose/outfit/camera/appearance and random two-panel preset features, catalog/prompt-composition code, original pose drawables and provider-independent preset tests have been removed at user request. Prompt text, optional reference, history, continue-editing and prompt-assistant rules remain.
- Source version is 0.9.42 / versionCode 54 (previous successful build: v0.9.41 / versionCode 53), with synchronized workflow version defaults/title. Use full mode for builds containing these domain/ViewModel changes. Historical sections below describe past milestones and are superseded by this current summary where they conflict.
- Visible chat providers only: Cloudflare Workers AI (@cf/zai-org/glm-4.7-flash), APIPod (grok-4.5, grok-4.6), UncensoredLLM (glm-5.3-uncensored, glm-5.3-abliterated, deepseek-v4-pro-uncensored, gemma-4-31b-queen, glm-5.3-flash-abliterated). The five UncensoredLLM presets follow the supplied catalog selection, not a verified release-date or quality ranking. Default remains glm-5.3-uncensored; the former Flash selection migration, encrypted Key namespace and custom IDs are preserved. Public catalog prices checked 2026-11-26 and per-model estimates are shown in selection rows; actual charges follow provider settlement. Response quality, model identity and account-specific access remain unverified. The retired APIPod DeepSeek Flash selection still restores to the APIPod default.
- Image generation uses APIPod only (z-image-spicy / z-image-spicy-pro; qwen-image-edit-spicy for a reference). Removed Venice chat/image models, clients, balance queries, settings/UI wiring, unknown-result recovery and provider-only tests. No placeholder provider selector remains on the image screen.
- Future paid-model/provider recommendations and integrations require verified API top-up support for Alipay or WeChat Pay (at least one), based on current official payment information. Website subscription payments do not prove API-credit support. Truly free/no-top-up use remains eligible without this requirement. Existing integrations do not establish current payment availability.
- Removed hidden Groq/OpenRouter chat integrations and Cloudflare image, AI Horde and Runware image implementations, settings/UI callbacks, routing and provider-only rules/tests. Cloudflare chat and existing active encrypted credentials remain.
- APK/AAB binaries must never enter source commits. Current tracked APKs are removed; past Git history is unchanged. Builds upload versioned Actions artifacts only, with 30-day retention and contents: read. No repository-writing build step. The artifact contains PhotoEdit-v<versionName>.apk; downloads require GitHub access.
- Only explicit user requests trigger APK builds. Current full build verification is recorded at the end of PROGRESS.md; real API/device behavior remains unverified.
- UncensoredLLM uses fixed HTTPS Chat Completions, non-streaming, a 2048-token output request in prompt/chat mode (8192 in novel mode), bounded prompt/chat context and full current-chapter novel context and no automatic retry/failover. Key is empty by default and saved in distinct uncensoredllm_chat_private encrypted storage. Existing platform selection is preserved; choose the new platform explicitly. Public pricing/payment/API references: https://uncensoredllm.ai/pricing , https://uncensoredllm.ai/terms , https://uncensoredllm.ai/docs . Alipay/WeChat Pay API funding is documented; checkout/account behavior remains to be verified by the user.

## Purpose
A free native Android application for preparing images and short-form video materials, including Douyin/TikTok-style vertical content.

## Functional roadmap
1. Equal-grid splitter: 2x2, 3x3, 4x4 and configurable row/column counts; preview and export numbered tiles.
2. Batch image processing: resize, crop, compress, convert supported formats, and batch export.
3. 9:16 composition: crop, fit and background fill for vertical output (e.g. 1080x1920).
4. Still-image motion video: pan, zoom, keyframes, transitions and H.264 MP4 export.

## Technical decisions
- Language: Kotlin.
- UI: Jetpack Compose with Material 3.
- Photo processing: Bitmap and Canvas; OpenCV not needed for equal-grid splitting.
- Video: plan for OpenGL ES + MediaCodec; implementation details to be validated on devices.
- Storage: Android Photo Picker / Storage Access Framework / MediaStore as appropriate.
- Build: Gradle + GitHub Actions, with downloadable APK artifact.
- Network: offline core features; optional AI features require internet and provider credentials.
- Distribution: share APK directly; configure durable release signing before public releases.

## Platform strategy
- Android first; support vivo S18 and other compatible Android devices.
- Future iOS version planned, but not in the initial milestone.
- Keep processing parameters, data models, and algorithms conceptually separate from Android UI and platform APIs so an iOS implementation can reuse specifications.
- Do not introduce Kotlin Multiplatform yet; reassess when iOS development begins.

## V0.2 implementation decisions
- Minimum Android SDK: 26; target/compile SDK: 35. Application ID: com.photoedit.app.
- Chinese Compose UI, image picker, source preview, 2x2 / 3x3 / 4x4 equal-grid preview and PNG gallery export.
- Preserve aspect ratio; centered crop of width % columns and height % rows pixels produces identical tile sizes. No square crop.
- Number tiles left-to-right, top-to-bottom. Export uses decoded source, not preview thumbnails.
- Decode to at most approximately 8 megapixels and 4096 pixels per dimension using power-of-two sampling; show actual processing resolution. EXIF rotation and mirroring are applied.
- Android 10+: MediaStore pending writes to Pictures/PhotoEdit, no storage permission. Android 8/9: request WRITE_EXTERNAL_STORAGE and insert through MediaStore.
- No INTERNET permission or remote processing. Cloud-only picker items may require downloading by the system picker; use on-device photos for offline operation.
- Lightweight single-module MVVM: ui/screens, ui/components, ui/theme; viewmodel coordinates processing; domain/GridSpec is platform-independent; processing/ImageProcessor owns Android APIs.
- Public distribution still needs durable signing; CI debug keystore may differ between clean builds. Do not uninstall an existing app unless its data is backed up.

## Working environment
- Local: D:\Projects\PhotoEdit (exists and is a Git repository; remote origin configured).
- Remote: https://github.com/a772485252/PhotoEdit
- No Android Studio or Java installed locally at project kickoff.

## Cloudflare AI integration — personal defaults
- The app uses a configured Cloudflare account identifier; its value is supplied through protected local configuration and is intentionally not recorded in project documentation.
- Pre-fill this Account ID in the future AI settings screen; retain an editable override.
- API Token must remain empty by default, entered on-device and stored using Android Keystore-backed encryption; never commit it or embed it in the APK.
- Personal use; cloud text-to-image/reference-image editing planned. Keep existing offline tools available without credentials.
- V0.3 adds an AI tab: editable account ID, masked token, save/clear local settings, text-to-image and one-reference-image generation, result preview and PNG gallery save.
- Direct HTTPS multipart requests to api.cloudflare.com; fixed FLUX.2 Klein 4B model, 1024x1024 output. Reference image is EXIF-normalized and reduced to max 511px per axis before PNG upload.
- No requests until the user taps Generate. No automatic retries or paid/provider fallbacks. Code 3036 explicitly reports daily quota exhaustion, 3040 capacity and 5035 paid-plan requirements.
- Platform Free-plan enforcement provides the spending limit. App cannot guarantee zero charges for an account already on a paid plan, nor accurately query remaining quota.
- Android Keystore AES-GCM encrypts the saved token in app-private preferences. Token is not saved to a Bundle, logs, source or CI; application backup stays disabled.
- Existing offline grid splitter is retained. AI image generation sends requests only on Generate; V0.4 chat sends text only on Send.
- AI integration is build-testable without credentials, but real endpoint behavior and identity consistency require device/account validation.
- Additional free providers are not configured: same-provider models share the account daily quota, so swapping them does not replenish it.

## V0.4 independent prompt assistant
- Explicit user requirement: chat must not consume Cloudflare image-generation quota.
- Separate provider: Groq REST Chat Completions, fixed https://api.groq.com/openai/v1/chat/completions and openai/gpt-oss-20b.
- Requires a separate user-created Groq API Key. Never reuse or send Cloudflare credentials to Groq, or Groq credentials to Cloudflare.
- Reuses AES-GCM storage implementation with a distinct preferences namespace and Keystore alias; original Cloudflare alias is preserved for compatibility.
- Chinese prompt-writing mode and general chat mode; mode change starts a new chat. Text only, no reference-image upload, no browsing or external tools.
- Successful replies can be copied; prompt-mode replies up to 4000 characters can populate the image prompt without starting generation. Existing reference image remains selected.
- Bound request context to 3 previous complete turns / 6000 characters plus system instruction, current input max 2000 characters, reply budget 2048 completion tokens including reasoning.
- Free Groq account subject to independent RPM/TPM/RPD/TPD limits. No automatic retry, account upgrade or paid fallback. Already-paid accounts are billed according to their platform settings.
- History stays only in ViewModel memory; no disk or Bundle persistence. Failed sends retain input and successful prior history.
- Official references: https://console.groq.com/docs/rate-limits and https://console.groq.com/docs/api-reference .

## V0.5 selectable chat platforms and models (historical milestone)
- Retain Groq and add OpenRouter; enum-based fixed endpoints and shared HTTP transport. No added SDK or Gradle dependency.
- Default first-run platform is OpenRouter; save last platform and per-platform model IDs locally.
- Groq retains groq_chat_private preferences/Keystore identity; OpenRouter uses openrouter_chat_private. Never migrate or reuse tokens across platforms. Cloudflare remains unchanged.
- Models: per-platform presets, custom model ID, explicit OpenRouter catalog refresh/search. Catalog input/output modalities must include text; exclude non-chat endpoints when supplied.
- OpenRouter defaults to :free variants; paid/custom non-free access requires explicit session-only opt-in. When off, request provider.max_price prompt/completion/request = 0 and allow only :free or openrouter/free. No paid tools/plugins enabled.
- Presets are convenience entries, not proof of live availability. Refresh reads platform catalog prices and preserves selection; failures keep the previous catalog.
- No automatic catalog fetch at startup, retry, cross-platform failover or paid-model fallback. OpenRouter may route the selected model among its own providers; manual openrouter/free may select different free models.
- Existing bounded text context, prompt transfer and encrypted user-key storage retained. Changing platform/model/mode starts a new conversation and keeps the current input draft.
- New ChatModels rules/tests cover custom model validation, paid gating, unknown prices and preserved Groq storage identity. CI runs unit checks, lint and APK build; actual API/device validation still requires on-device keys.
- Historical milestone version: 0.9.1 / versionCode 13.
- Official contracts: https://openrouter.ai/docs/api_reference/overview , https://openrouter.ai/docs/api-reference/models/get-models , https://openrouter.ai/docs/guides/routing/provider-selection .

## Personal persistent debug signing
- Reuse standard debug signing via one Actions secret PHOTOEDIT_DEBUG_KEYSTORE_BASE64. No separate password secrets or release-signing configuration. See docs/SIGNING.md.
- Push/manual publishing requires this key; PR checks use disposable keys and never publish latest-apk. Secret provisioning and signed CI build verified in run 41954151050; APK certificate matches the persistent key. Device update verification remains pending. Debug signing explicitly resolves HOME/.android/debug.keystore; workflow rejects certificate mismatches before publication.

## V0.6 offline pose picker
- Bundle 24 original VectorDrawable diagrams, front view with legs separated; 18 standing and 6 seated. No third-party image redistribution or new dependencies.
- AI prompt button opens category grid and preview; confirmation replaces only a managed pose paragraph. Existing text/reference preserved, no automatic generation or upload.

- V0.6.1 AI layout uses a compact header, scrolling conversation, and bounded bottom composer; credentials/details are in a scrollable settings dialog. Attachments display as small thumbnails, and keyboard uses adjustResize.

## V0.7 AI Horde
- Add optional free community image generation via https://aihorde.net/api/v2. Blank key uses anonymous 0000000000; personal key uses a separate encrypted namespace. No paid fallback or automatic resubmission.
- Default first selection AI Horde; persist chosen platform, model and NSFW flag. Existing provider credentials unchanged. Keep draft/reference on platform switch.
- 512x512, 25 steps, one image, platform allow_downgrade; optional img2img uses max512 WebP input, denoising strength 0.55. Model availability and compatible workers vary; refresh active model list explicitly.
- NSFW requests default enabled per user's preference; node/platform rules remain enforced. trusted_workers=true. Registered requests shared=false; anonymous txt2img sharing is controlled by Horde.
- Poll check endpoint every 3 seconds, retrieve status/results only when done. Keep ID and submitted prompt/reference flag in ViewModel memory; stop waiting and resume query reuse ID. Explicit server cancel available when not polling. No disk chat history; process exit loses pending task handle.
- Show real queue estimates, disable changing input while a task is pending, preserve draft on errors, distinguish timeout/unknown submission. Existing API Key masking/signing remain unchanged.

## V0.7.1 512px portrait defaults
- Keep output 512x512. Default Realistic Vision, with AbsoluteReality quick choice; migrate only legacy stable_diffusion default once and preserve explicit custom models.
- These two SD1 portrait models use DPM++2M/Karras, 28 steps, CFG6 and transparent photographic/negative prompt augmentation; custom models retain generic original settings. No automatic prompt translation.
- Disable allow_downgrade for every Horde request; insufficient Kudos is surfaced rather than silently lowering quality.
- Reference changes use selectable 0.35/0.55/0.65 strength, default 0.55; WebP quality100 max512 input, fit aspect preserved. Lower strength favors source retention but does not restore lost detail or guarantee identity.

## V0.8 APIPod paid image provider
- Optional provider with distinct apipod_private encrypted Key; retain free Horde as default and existing providers. No auto billing or provider fallback.
- Explicitly show selected request model and indicative per-request charge: z-image-spicy ($0.015) / optional z-image-spicy-pro ($0.025) for text; qwen-image-edit-spicy ($0.04) for one reference. Prices subject to platform settlement; usage.cost displayed when supplied.
- Normal fixed HTTPS API only. Show documented mainland China/Hong Kong/Macau restriction; do not promise VPN access or implement any region-bypass mechanism.
- Async POST with per-logical-operation Idempotency-Key and retained exact body/key; authenticated status polling with bounded backoff/jitter. In-memory pending state survives local stop/poll failures; continue-query reuses task ID or same idempotent create. No automatic POST retries.
- Data-URI PNG reference max1024, body bounded; results download without forwarding Key, HTTPS/no redirects/private-address filtering, bounded bytes and decode size.
- Stop-wait pauses locally only. Explicit confirmed end-tracking does not cancel platform task or refund. All history/operation handles are session memory only; do not force-close while task unresolved.

## V0.9 Venice image provider
- Optional paid provider, distinct encrypted venice_private Key; no SDK/dependencies and existing defaults/signing preserved.
- Text: Lustify v8 (lustify-v8) 1024x1024, indicative $0.01. One reference or previous result: FireRed image edit, indicative $0.04. Explicit routing/prices displayed before submission. PNG reference max1024 with256 minimum short edge; no paid prompt enhancement.
- Synchronous binary responses, bounded decode and fixed HTTPS destination. Keep default platform content processing; report blurred output. Content acceptance/anatomy not guaranteed.
- No automatic retries or claimed server cancellation/status queries. Ambiguous outcomes lock new submission until user checks usage and acknowledges; input/result retained. All operation state session-only. See docs/VENICE.md.

## V0.9.1 pose catalog
- 29 selected full_sexy IDs and detailed original Chinese pose prompts; generic original vector category illustrations, no upstream image assets. See docs/POSES.md.


## Testing strategy — lightweight and mandatory
- Keep the existing JUnit unit-test module; do not remove it to avoid a stale or failing assertion.
- Test only critical, deterministic domain logic: provider/model ID validation, API key and prompt validation, price/model routing, image/reference dimension constraints, and important error classification.
- Avoid unnecessary UI tests, snapshot suites, broad network mocks, and test-only architecture. Add such tests only when a concrete risk justifies the maintenance cost.
- When a model ID, default, price, routing rule, or validation behavior changes, update its focused test in the same change.
- Diagnose failures before changing tests. Fix production code when behavior is wrong; update assertions only when the intended behavior has deliberately changed. Never delete a valid test merely to make CI pass.
- Unit tests run in CI before APK publishing and are not packaged into the APK, so retaining JUnit does not increase installed APK size.
- Current approach: small focused tests, build/lint/test gate, then real-device/API verification for behavior that unit tests cannot prove.


## Current Prompt Assistant providers and billing visibility (2026-11-06)
- Active selectable chat providers in current source/UI: Cloudflare Workers AI (default GLM-4.7-Flash), Venice AI (Venice Uncensored 1.2), and APIPod (Grok 4.5). APIPod Grok 4.5 uses the APIPod provider and the shared encrypted APIPod key; it is not a direct xAI account integration.
- Chat header displays the selected model name and model ID, plus a per-10,000-Chinese-character price guide for known models. Estimate assumes approximately one token per Chinese character; actual tokenization and usage vary.
- Public price references used for the estimates:
  - Cloudflare GLM-4.7-Flash: $0.0605/M input tokens and $0.40/M output tokens; approximately 55 input / 364 output Neurons per 10,000 assumed tokens. Workers AI free allocation is 10,000 Neurons/day; the app does not query remaining account Neurons.
  - Venice Uncensored 1.2: $0.20/M input and $0.90/M output tokens. The app can query the documented API key rate-limits/balances endpoint and display USD, DIEM, and bundled credits when returned.
  - APIPod Grok 4.5: published xAI-default route is $1.40/M input and $4.20/M output tokens; Grok Lite is $0.20/M and $0.60/M. Because APIPod channel routing can vary, the app displays a reference range rather than claiming a fixed per-request charge.
- APIPod API-key balance is not currently queried inside the app; the UI directs users to the APIPod console. Do not invent or call undocumented balance endpoints. Cloudflare remaining Neurons are also not queried in-app.
- Actual tokenization, context length, model routing/channel, cache usage, and provider price changes affect final charges. The per-character figures are estimates only, not a billing guarantee.
- Public references: https://developers.cloudflare.com/workers-ai/models/glm-4.7-flash/ ; https://developers.cloudflare.com/workers-ai/platform/pricing/ ; https://docs.venice.ai/api-reference/endpoint/api_keys/rate_limits ; https://www.apipod.ai/llm/xai/grok-4.5 .
- Current source version: 0.9.23 / versionCode 35. APK workflow remains manual-only; do not build unless the user explicitly requests an APK.

## Documentation and privacy requirements (current, 2026-11-06)
- Follow AGENTS.md rule 7: document new features and deliberate design/config/model/API/build-rule changes as applicable. Pure bug fixes do not require PROGRESS.md, PROJECT.md or UI_DESIGN.md updates; do not backfill exempt fixes. Requested rule edits update their actual rule sources without a duplicate progress entry.
- At the start of each new session, read AGENTS.md, PROJECT.md, and the latest end of PROGRESS.md. Source code is authoritative if a discrepancy is found; the bug-fix documentation exception still applies.
- Never put API keys/tokens/passwords, signing material or fingerprints, personal/account identifiers, private request/task IDs, emails/phone numbers, precise locations, personal photos/metadata, exact account balances/usage, or other private user information in project documentation, commit messages, tests, or logs.
- Keep documentation limited to project-level technical facts, public API contracts, and non-sensitive test/build outcomes. Audit diffs for accidental disclosure before committing.
- Current source version: 0.9.22 / versionCode 34. APK workflow remains manual-only; do not build unless the user explicitly requests an APK.


## Prompt Assistant provider selector (current, 2026-11-06)
- “模型与 API 设置” dialog offers Cloudflare · GLM, Venice · Uncensored, and APIPod · Grok 4.5. APIPod's chat model ID is `grok-4.5`; it reuses the encrypted APIPod key shared with image generation.
- Provider choices use a two-row layout so APIPod remains visible on narrow devices. This provider selector is for text chat/prompt expansion; it is distinct from image-generation model selection.
- Current source version: 0.9.24 / versionCode 36. APK workflow remains manual-only.


## UI design system and implementation guidance (current)
- UI framework: Jetpack Compose + Material 3. Reuse the existing theme and shared components in `ui/theme` and `ui/components`; avoid one-off styling where a shared pattern exists.
- Layout principles: phone-first, adaptive width, clear hierarchy, consistent spacing/typography/shapes, reachable primary actions, and readable localized labels. Prefer wrapping or grouped rows over clipped horizontal control rows.
- Review all relevant states: empty, loading, error, selected, disabled, long text, keyboard visible, and scroll behavior. Consider narrow Android phone widths, system bars, dialogs, and font scaling.
- Before editing a screen, inspect the whole screen and its parent container rather than changing a single control in isolation. Use Material 3 conventions and preserve visual consistency across screens.
- No dedicated Android UI/Product Design skill or standalone design-system document is currently present in the repository or installed skill catalog. Follow AGENTS.md UI design and review rules until one is added.


## UI design standard (mandatory)
- The project-wide UI and interaction design standard is maintained in `UI_DESIGN.md`. Read it before every UI change.
- UI decisions must account for user feel, mobile ergonomics, one-hand reachability, screen insets/keyboard/scrolling, accessibility, and all relevant UI states.
- UI must be designed around real business logic: user goals, validation, constraints, side effects, permissions, costs, API availability, and error recovery. Do not create controls or promises unsupported by implementation.
- UI_DESIGN.md is the source of truth for reusable interaction and visual rules; AGENTS.md makes following it mandatory.


## APK workflow run naming (current)
- GitHub Actions manual APK runs display `PhotoEdit v<versionName> · Android APK` in the Actions run list.
- The `workflow_dispatch` input `app_version` defaults to the current app version and is validated against `app/build.gradle.kts` before any build starts. If the app version changes, update the default; mismatches fail early instead of producing a misleading run title.


## Prompt determinism and anatomy integrity (current)
- Pose presets describe body position only; camera presets independently determine direction, height and full-body framing. Do not embed competing camera directions inside pose descriptions.
- Prompt-assistant system guidance asks for one definite selection per visual dimension, avoiding alternatives or ambiguous phrasing while respecting explicitly selected outfit, pose and camera.
- PromptComposer adds one managed anatomy-quality block to generated composed prompts: natural limb proportions, correct counts, complete hands/feet/fingers, and no duplicated, missing, fused or unintentionally cropped limbs. This is a quality instruction, not a guarantee of image model output.
- Source version 0.9.25 / versionCode 37; the manually dispatched APK workflow default version is 0.9.25. No automatic APK build.


## Prompt assistant close full-body default (current)
- In the Prompt Assistant's Generate Prompt mode (including APIPod Grok 4.5), the system instruction defaults to close full-body framing: subject fills most of the frame while head, hands, and feet remain fully visible with a small safe margin.
- The assistant must pick a single definite pose/camera direction when unspecified, respect user-specified composition, avoid mutually exclusive alternatives, and return one directly usable prompt rather than options or explanations.
- Anatomy-quality guidance applies to this chat-generated text too; no guarantee of image-model compliance. This changes chat prompt generation guidance, not image generation or API routing.


## Editable prompt-assistant instructions (v0.9.26)
- In Generate Prompt mode, an “扩写规则” control opens one editable multi-line instruction field with Save, Cancel and Restore Default actions.
- The custom instruction is stored locally in Android SharedPreferences and applied as the system instruction to future prompt-generation requests for all active chat providers; ordinary chat keeps its own default instruction. No prompt history is persisted.
- Saving or restoring rules updates the system instruction for the next prompt request without clearing the in-memory conversation or unsent input draft. The default instruction remains ChatRules.SYSTEM_PROMPT. Existing conversation context is retained and may still inform the next request. Maximum rule length is 8000 characters; empty rules cannot be saved.
- No network request is made when editing rules. Source version 0.9.26 / code 38; APK workflow remains manual-only.


## V0.9.27 prompt framing refinement
- Default prompt assistant instructions prioritize fully visible head, hands and feet with narrow safe margins before maximizing subject size. Minimize unnecessary background space and perspective distortion. Existing locally saved custom instructions are preserved until the user selects Restore Default.
- Manual APK workflow version updated to 0.9.27 / versionCode 39.


## APK build modes and performance (current)
- Manual-only GitHub Actions workflow offers Quick (default) and Full modes; run title includes app version and selected mode.
- Quick: `gradle --build-cache --parallel assembleDebug`. It compiles and packages the APK, then performs the same fixed-keystore signature verification and publication steps. It skips unit tests and Android Lint; therefore it does not establish behavioral correctness or lint cleanliness.
- Full: `gradle --build-cache --parallel testDebugUnitTest lintDebug assembleDebug`, followed by identical signature verification and publication.
- Gradle setup-gradle action caches Gradle user-home dependencies/state. Neither mode runs `clean` or disables build cache, allowing incremental/cache reuse on compatible runners.
- Use Quick for routine UI/text-only changes. Use Full for domain/business rules, API/provider, storage, image-processing, dependency changes, and important milestone releases.

## V0.9.28 Screen-off image generation (2026-11-06)
- Added a user-started Android foreground service for AI image generation. The service displays an ongoing notification and holds a bounded 30-minute partial wake lock so the existing ViewModel request/polling coroutine can continue while the display is off.
- The notification opens PhotoEdit and explicitly states that the generated result is previewed in-app and is not automatically saved to the gallery. Gallery export remains behind the existing explicit “保存图片” action.
- Added the Android foreground-service/data-sync and WAKE_LOCK declarations. No WorkManager dependency or provider/API routing change.
- Scope/limitations: this protects normal screen-off operation while the app process remains alive; it does not make provider task state durable across force-stop, process death, device reboot, or OEM battery-manager termination. Doze/network policy and vendor power management may still affect connectivity. Results remain in ViewModel memory and are not written to gallery automatically.
- Source version 0.9.28 / versionCode 40. APK workflow remains manual-only.


## V0.9.30 Preserve Prompt Assistant conversation when editing rules (2026-11-06)
- Fixed Save Rules and Restore Default: both operations previously cleared the in-memory chat messages. They now update only the active prompt instruction and status notice; the conversation transcript and unsent composer draft remain unchanged.
- The updated instruction is used on the next prompt-mode request. Existing conversation turns remain available as context; users can explicitly start a new chat when they want a clean context.
- Updated the rule-editor explanation to state that the current conversation and input draft are retained. Added a focused ChatRules test proving a custom system instruction can be applied while previous conversation turns remain in the request context.
- Source version 0.9.30 / versionCode 42. APK workflow remains manual-only; this release is built only on explicit user request.


## V0.9.31 Prompt Assistant background generation (2026-11-06)
- Added a dedicated foreground service for Prompt Assistant send and regenerate actions. It starts only after the user explicitly taps Generate/Regenerate, shows an ongoing notification, and holds a bounded 30-minute partial wake lock while the existing ViewModel request runs.
- The chat request remains in ChatViewModel and uses the existing provider/model/key and billing path; no duplicate request, automatic retry, new API, or dependency was introduced. The service improves process priority and screen-off CPU availability but does not make the request durable if Android kills the app process or the user force-stops it.
- Added a separate notification channel and service declaration. Chat UI now explains that the user can switch apps during generation and that notification visibility depends on Android notification permission/settings.
- The generated text remains in the existing in-memory chat state. No automatic file/gallery write or chat-history persistence was added.
- Source version 0.9.31 / versionCode 43. APK workflow remains manual-only.

## 2026-11-07 prompt assistant interaction update
- Prompt assistant displays compact provider/model summary; cost and model metadata are expandable rather than always occupying the conversation viewport.
- Mobile composer uses a full-width input and full-width primary action, with mode and secondary settings controls on separate rows.
- Chat HTTP 403 reports a service-side rejection with possible causes, not a verified content-moderation diagnosis. No automatic paid retries or model switching.
- Device/API verification and full CI checks remain pending until user requests an APK build.

## Venice optional DeepSeek text model (2026-11-07)
- Prompt assistant Venice selector offers DeepSeek V4.1 Flash Uncensored (ID deepseek-v4-1-flash-uncensored) alongside Venice Uncensored 1.2. Uses existing Venice API Key, HTTPS chat client and per-token billing. APIPod credits cannot fund Venice requests.
- Venice public listed prices: USD 0.33 input / 1.32 output per million tokens; displayed character-based estimate is approximate. Model availability and credits require user account verification.

## APIPod Grok 4.6 (2026-11-07)
- Prompt assistant APIPod models include grok-4.5 (default) and grok-4.6 (optional). Both use existing APIPod credentials, client, and balance. Grok 4.6 API ID is `grok-4.6` and displayed estimated pricing uses APIPod xAI channel rates; actual billed usage may differ.
- Build only on explicit user request for APK download; pending build verification.

## 2026-11-07 Versioned APK filenames
- APK publish workflow now writes `latest-apk/PhotoEdit-v<versionName>.apk` alongside legacy `latest-apk/PhotoEdit-debug.apk`, preserving old link compatibility. Version read from Gradle. Change applies on next successful build; not retroactively published.

## 2026-11-07 Versioned-only APK policy
- User confirmed legacy `PhotoEdit-debug.apk` URL need not be maintained. Workflow now publishes only `latest-apk/PhotoEdit-v<versionName>.apk`, version read from Gradle; existing legacy file may remain but is no longer updated or recommended.
- Updated AGENTS.md mandatory rules and workflow publishing. No build triggered for this configuration-only request; verify on next explicitly requested build.

## 2026-11-08 v0.9.35 APIPod shared-key synchronization
- Chat send and regenerate now reload the encrypted APIPod Key from shared storage immediately before the request, preventing stale in-memory credentials after the image screen changes the Key. Missing saved Key produces a clear error; no automatic retries or paid calls added.
- Chat HTTP error handling recognizes `insufficient_user_quota` specifically instead of treating it as a generic permission/region/content HTTP 403; preserves sanitized server details.
- Changed ChatViewModel.kt, ChatClient.kt, app/build.gradle.kts, android-apk.yml. Version 0.9.35 / versionCode 47. No APK build requested yet; compilation, tests, and live provider verification pending. This does not prove the remote quota issue is resolved.

## APIPod DeepSeek Flash prompt-assistant option (2026-11-08)
- APIPod text model preset `deepseek-flash` added alongside Grok 4.5/4.6, using the same encrypted APIPod key and existing Chat Completions endpoint. No new provider, SDK, or image-generation changes.
- Indicative pricing: $0.15 input / $0.60 output per million tokens; app displays approximate 10k-character guidance. Availability, billing and content policy require live user-key testing.
- Venice official API remains temporarily unsuitable due to unavailable payment/recharge access; do not suggest it as an immediately actionable integration.


## Offline dress-change montage (implementation in progress, 2026-11-08)
- New pure Kotlin DressChangePlanner defines deterministic 8/12/15-second pop-style beat timelines for 2–30 photos. Music references are deliberately null until original or licensed audio assets are supplied.
- Target behavior: multi-select and reorder photos, beat-synchronized cuts, motion/transition rendering, automatic soundtrack, 9:16 H.264/AAC MP4 export, explicit gallery save. These UI/render/audio/export capabilities are NOT implemented yet.
- Offline only, no paid video API. Do not bundle unlicensed Douyin songs. No APK build until explicitly requested.

- Milestone 2: added DressChangeViewModel and DressChangeScreen; Android multiple-image picker (up to 30), ordered photo list with move up/down/remove, beat cue time labels and fourth horizontally scrollable navigation tab. The screen explicitly states MP4 export and music are not available yet. Existing image and chat screens preserved.

- Milestone 3: corrected MainActivity fourth-tab routing (previous code accidentally rendered ChatScreen for tab 3). Added pure DressChangeMotion frame transform planner (720x1280, 30 FPS, alternating pan/zoom and short beat fade). It only computes frames; no actual image renderer, audio or MP4 encoder yet.

- Frame rendering adapter: processing/DressChangeFrameRenderer draws normalized Ken Burns transforms into a caller-provided Canvas, including beat-cut fade/flash, without allocating a full-resolution bitmap per frame. This is a renderer component, not yet an MP4 encoder.

- Milestone 4: added processing/DressChangeVideoExporter using Android MediaCodec AVC byte-buffer YUV420 and MediaMuxer, 720x1280 at 30fps, 3 Mbps; ViewModel/UI now expose an explicitly labeled silent MP4 test export with progress and cache-only output. This is not yet the promised one-click music video: audio, preview, manual gallery save, foreground execution and encoder/device compatibility are pending. This implementation has not been built or tested.

- Milestone 5: explicit manual MP4 gallery saving via MediaStore.Video (Movies/PhotoEdit, pending transaction on Android 10+; legacy permission requested on Android 8/9), VideoView in-app preview, save status and disabled duplicate-save action. The existing output is still silent and is generated in app cache first. Background persistence and licensed automatic music remain pending; no APK build/device validation.

- Milestone 6: original, offline synthesized dance-beat PCM generator added in domain/DressChangeBeatAudio, with deterministic chunk-based tests. It is NOT connected to the MP4 encoder yet, so current export remains silent. Also invalidates stale video output after photo reorder/remove and defers MP4 size validation until muxer finalization. Future work: AAC encode and mux, audio preview, device tests.

- Milestone 7: added processing/DressChangeAudioMuxer, which encodes original beat PCM to AAC-LC and remuxes finished H.264 video and audio into one MP4. ViewModel now performs two-stage video/audio export; UI labels the track as original synthesized electronic rhythm, not licensed trending music. Silent intermediate is deleted after mux attempt; completed video remains cache-only until manual gallery save. Not compiled or device tested; foreground/background reliability and codec compatibility remain pending.

- Personal-use simplification review (2026-11-09): keep the current small MVVM/domain/processing layout; avoid new frameworks, foreground-service machinery or configurable pipelines until proven necessary. Optimized original-beat synthesis from per-sample beat-list scans to a moving cursor and moved gallery thumbnail decoding off the Compose main thread. Current two-pass audio/video mux is a compatibility compromise, not yet optimized into a single muxer; no unverified major encoder rewrite.
