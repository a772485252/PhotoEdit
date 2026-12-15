# PhotoEdit — APIPod Image Provider

APIPod is the sole active cloud image provider in `AI 图片`. Enter and save your APIPod API Key on-device (stored in Android Keystore AES-GCM encrypted `apipod_private` storage, shared with APIPod chat).

## Models & Indicative Pricing
- **Z-Image / Qwen Spicy** (default): text `z-image-spicy` (`$0.015`/request), edit `qwen-image-edit-spicy` (`$0.04`/request).
- **Z-Image Pro / Qwen Spicy**: text `z-image-spicy-pro` (`$0.025`/request), edit `qwen-image-edit-spicy` (`$0.04`/request).
- **Seedream 5.5 Spicy (1K)**: text `seedream-5.5-spicy` (`$0.02`/request, `resolution = "1K"`), edit `seedream-5.5-spicy-edit` (`$0.028`/request for 1K single reference, `resolution = "1K"`, omits `aspect_ratio` to inherit reference ratio).
- Prices reviewed from public APIPod model pages (Z-Image/Qwen 2026-11-05; Seedream 5.5 Spicy 2026-12-15); actual settlement is controlled by APIPod (`usage.cost` displayed when returned). No fabricated balance or quota.
- Reference PNG is scaled to max 1024px longest edge, encoded as a data URI (persisted by APIPod as an asset), and max prompt length is 2000 characters validated before submission without truncation. Prompt rewriting (`prompt_extend`) is disabled.
- Region note: APIPod model pages state these Spicy routes are unavailable in mainland China, Hong Kong, and Macau. VPN access is not guaranteed, and no region-bypass/proxy logic is implemented.

## Async Operation & Concurrency
- Up to 4 concurrent in-page image tasks (`ApiPodRules.MAX_CONCURRENT_TASKS = 4`) can run simultaneously; each task is an independent paid operation.
- Each task prepares its exact request body, key snapshot, and UUID `Idempotency-Key` before `POST /v1/images/generations`, retains `task_id`, and polls `GET /v1/images/status/{id}` with bounded backoff/jitter.
- No automatic POST retries. Ambiguous/network/timeout failures retain the task in `PENDING` state so “继续查询” reuses the same `ApiPodOperation` without creating a duplicate charge. Definitive 4xx submission failures and terminal platform failures/cancellations clear the pending handle.
- “停止本机等待” pauses local polling only. “结束本地跟踪…” requires confirmation and does not cancel or refund the platform task.
- All task handles and image results stay in ViewModel memory (protected during screen-off via `GenerationForegroundService` active-task ref-counting); process termination discards pending handles. Result downloads never forward API credentials and disallow redirects or private/local addresses.

## Official References
- https://docs.apipod.ai/endpoint-conventions
- https://docs.apipod.ai/asynchronous-tasks
- https://docs.apipod.ai/query-image-task
- https://docs.apipod.ai/openai-image-sync
- https://docs.apipod.ai/error-codes
- https://www.apipod.ai/models/qwen-image-spicy/qwen-image-edit-spicy
- https://www.apipod.ai/models/qwen-image-spicy/z-image-spicy
