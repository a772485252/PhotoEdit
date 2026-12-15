package com.photoedit.app.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.photoedit.app.domain.ApiPodImageRoute
import com.photoedit.app.domain.ApiPodRules
import com.photoedit.app.ui.components.PhotoPreview
import com.photoedit.app.viewmodel.AiUiState
import com.photoedit.app.viewmodel.ImageTask
import com.photoedit.app.viewmodel.ImageTaskStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiScreen(
    state: AiUiState,
    onPrompt: (String) -> Unit,
    onChoose: () -> Unit,
    onRemove: () -> Unit,
    onGenerate: () -> Unit,
    onSaveTask: (Long) -> Unit,
    onClearTasks: () -> Unit,
    onUseTask: (Long) -> Unit,
    onReusePrompt: (Long, Boolean) -> Unit,
    onRemoveTask: (Long) -> Unit,
    onResumeTask: (Long) -> Unit,
    onStopTask: (Long) -> Unit,
    onAbandonTask: (Long) -> Unit,
    onApiPodKey: (String) -> Unit,
    onSaveApiPodKey: () -> Unit,
    onClearApiPodKey: () -> Unit,
    onImageRoute: (ApiPodImageRoute) -> Unit
) {
    val context = LocalContext.current
    val history = rememberLazyListState()
    var showSettings by remember { mutableStateOf(false) }
    var showModelPicker by remember { mutableStateOf(false) }
    var showReference by remember { mutableStateOf(false) }
    var enlargedResult by remember { mutableStateOf<Bitmap?>(null) }
    var confirmAbandonTaskId by remember { mutableStateOf<Long?>(null) }
    var previousTaskCount by remember { mutableIntStateOf(state.tasks.size) }

    val hasReference = state.reference != null
    val apiPodModel = ApiPodRules.model(state.imageRoute, hasReference)
    val apiPodEstimate = ApiPodRules.estimate(state.imageRoute, hasReference)
    val hasKey = state.apiPodKey.isNotBlank()
    val runningCount = state.runningCount
    val pendingCount = state.pendingCount
    val canStartMore = runningCount < ApiPodRules.MAX_CONCURRENT_TASKS
    val hasClearableTasks = state.tasks.any { it.status == ImageTaskStatus.COMPLETED || it.status == ImageTaskStatus.FAILED }
    val canClear = hasClearableTasks || (runningCount == 0 && pendingCount == 0 && (state.prompt.isNotBlank() || hasReference))

    LaunchedEffect(state.tasks.size) {
        if (state.tasks.size > previousTaskCount && state.tasks.isNotEmpty()) {
            history.animateScrollToItem(state.tasks.lastIndex)
        }
        previousTaskCount = state.tasks.size
    }

    if (showReference && state.reference != null) {
        Dialog(onDismissRequest = { showReference = false }) {
            Surface(shape = MaterialTheme.shapes.large) {
                Column(Modifier.padding(12.dp)) {
                    PhotoPreview(state.reference, "参考图大图")
                    TextButton(onClick = { showReference = false }) { Text("关闭") }
                }
            }
        }
    }
    enlargedResult?.let { image ->
        ZoomableResultDialog(image, onDismiss = { enlargedResult = null })
    }
    confirmAbandonTaskId?.let { taskId ->
        AlertDialog(
            onDismissRequest = { confirmAbandonTaskId = null },
            title = { Text("结束 #$taskId 本地跟踪？") },
            text = { Text("这不会取消 APIPod 平台任务，也不会退费。平台任务可能仍在运行，请先在控制台核对，避免再次提交重复任务。") },
            confirmButton = {
                TextButton(onClick = { confirmAbandonTaskId = null; onAbandonTask(taskId) }) { Text("结束跟踪") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAbandonTaskId = null }) { Text("保留任务") }
            }
        )
    }
    if (showModelPicker) {
        AlertDialog(
            onDismissRequest = { showModelPicker = false },
            title = { Text("选择生图模型路线") },
            text = {
                Column(
                    Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "仅影响后续新提交的任务，不影响进行中任务。标价为公开参考估价，实际以平台结算为准。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    ImageRouteRadioList(
                        selected = state.imageRoute,
                        enabled = !state.initializing,
                        onSelect = { route ->
                            onImageRoute(route)
                            showModelPicker = false
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showModelPicker = false }) { Text("关闭") }
            }
        )
    }
    if (showSettings) {
        Dialog(onDismissRequest = { showSettings = false }) {
            Surface(shape = MaterialTheme.shapes.large) {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 560.dp)
                        .verticalScroll(rememberScrollState()).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("图片生成设置", style = MaterialTheme.typography.titleLarge)
                    Text("APIPod", style = MaterialTheme.typography.titleSmall)
                    Text("按次付费，不是免费额度。公开参考价：Z-Image 文生图约 $0.015（Pro 约 $0.025）、Qwen 编辑约 $0.04；Seedream 5.5 Spicy 1K 文生图约 $0.02、单图编辑约 $0.028；实际以平台结算为准。", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        state.apiPodKey, onApiPodKey,
                        label = { Text("APIPod API Key") },
                        singleLine = true,
                        enabled = state.canEditKey,
                        modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation()
                    )
                    if (!state.canEditKey && !state.initializing) {
                        Text("有进行中或待查询任务时暂不可修改 Key。", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Row {
                        TextButton(onClick = onSaveApiPodKey, enabled = state.canEditKey) { Text("保存 Key") }
                        TextButton(onClick = onClearApiPodKey, enabled = state.canEditKey) { Text("清除 Key") }
                    }
                    TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.apipod.ai/"))) }) { Text("打开 APIPod 控制台") }
                    Text("模型路线", style = MaterialTheme.typography.titleSmall)
                    ImageRouteRadioList(
                        selected = state.imageRoute,
                        enabled = !state.initializing,
                        onSelect = onImageRoute
                    )
                    Text("本次模型：$apiPodModel", style = MaterialTheme.typography.bodySmall)
                    Text("上传参考图最长边 1024 像素，编辑输出默认跟随参考图比例；文生图默认 1:1（Seedream 路线使用 1K 档）。", style = MaterialTheme.typography.bodySmall)
                    Text("支持同页连续提交，同时最多运行 ${ApiPodRules.MAX_CONCURRENT_TASKS} 个任务，每个任务独立计费。不会自动重试。", style = MaterialTheme.typography.bodySmall)
                    Text("Spicy 路线面向成年人，平台明确不向中国大陆、香港、澳门开放。VPN 不保证账号或模型可用；请先确认地区资格。平台与上游内容规则仍生效。", style = MaterialTheme.typography.bodySmall)
                    Text("点击生成才会向 APIPod 发送提示词和参考图。人物一致性需以结果为准。", style = MaterialTheme.typography.bodySmall)
                    state.message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    TextButton(onClick = { showSettings = false }, modifier = Modifier.align(Alignment.End)) { Text("完成") }
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
        val composerMaxHeight = maxHeight * 0.42f
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text("AI 图片", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    val subtitle = buildString {
                        append("APIPod")
                        if (runningCount > 0 || pendingCount > 0) {
                            if (runningCount > 0) append(" · 生成中 $runningCount/${ApiPodRules.MAX_CONCURRENT_TASKS}")
                            if (pendingCount > 0) append(" · 待查询 $pendingCount")
                        } else {
                            append(" · $apiPodModel")
                        }
                    }
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                }
                TextButton(onClick = onClearTasks, enabled = canClear) {
                    Text(if (runningCount > 0 || pendingCount > 0) "清空已完成" else "清空记录")
                }
                TextButton(onClick = { showSettings = true }) { Text("设置") }
            }
            HorizontalDivider()

            LazyColumn(
                state = history,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (state.tasks.isEmpty()) {
                    item {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("想创作什么画面？", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text(
                                "输入描述，或点左下角 + 添加参考图。点击生成后可继续选新图、写新提示词，同时最多运行 ${ApiPodRules.MAX_CONCURRENT_TASKS} 个任务。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (!hasKey && !state.initializing) {
                                TextButton(onClick = { showSettings = true }, contentPadding = PaddingValues(0.dp)) {
                                    Text("设置 APIPod Key")
                                }
                            }
                        }
                    }
                }
                items(state.tasks, key = { it.id }) { task ->
                    ImageTaskCard(
                        task = task,
                        saving = task.id in state.savingTaskIds,
                        canStartMore = canStartMore,
                        onPreview = { enlargedResult = it },
                        onUseAsReference = { onUseTask(task.id) },
                        onSave = { onSaveTask(task.id) },
                        onReusePrompt = { includeRef -> onReusePrompt(task.id, includeRef) },
                        onRemove = { onRemoveTask(task.id) },
                        onStop = { onStopTask(task.id) },
                        onResume = { onResumeTask(task.id) },
                        onAbandon = { confirmAbandonTaskId = task.id }
                    )
                }
            }

            Surface(tonalElevation = 2.dp, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)) {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = composerMaxHeight)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.message?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    state.reference?.let { reference ->
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Image(
                                reference.asImageBitmap(), "查看参考图",
                                Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).clickable { showReference = true },
                                contentScale = ContentScale.Crop
                            )
                            Text(
                                state.referenceLabel ?: "已选参考图",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onChoose,
                                enabled = !state.initializing && !state.loadingReference,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) { Text("更换") }
                            TextButton(
                                onClick = onRemove,
                                enabled = !state.loadingReference,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) { Text("移除") }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${if (hasReference) "参考图" else "文生图"} · $apiPodModel · 约 \$$apiPodEstimate（结算为准）",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { showModelPicker = true },
                            enabled = !state.initializing,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) { Text("换模型 ▾") }
                        if (!hasKey && !state.initializing) {
                            TextButton(
                                onClick = { showSettings = true },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                            ) { Text("设 Key") }
                        }
                    }
                    if (!canStartMore) {
                        Text(
                            "已有 ${ApiPodRules.MAX_CONCURRENT_TASKS} 个任务生成中，完成或停止任一任务后可继续提交",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = onChoose,
                            enabled = !state.initializing && !state.loadingReference,
                            shape = RoundedCornerShape(22.dp),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics { contentDescription = if (hasReference) "更换参考图" else "添加参考图" }
                        ) {
                            Text(if (state.loadingReference) "…" else "+", style = MaterialTheme.typography.titleLarge)
                        }
                        OutlinedTextField(
                            value = state.prompt,
                            onValueChange = onPrompt,
                            placeholder = { Text(if (hasReference) "描述修改要求…" else "描述想生成的画面…") },
                            minLines = 1,
                            maxLines = 3,
                            enabled = !state.initializing,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onGenerate,
                            enabled = !state.initializing && !state.loadingReference && hasKey && canStartMore && state.prompt.isNotBlank(),
                            shape = RoundedCornerShape(22.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text("生成")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageTaskCard(
    task: ImageTask,
    saving: Boolean,
    canStartMore: Boolean,
    onPreview: (Bitmap) -> Unit,
    onUseAsReference: () -> Unit,
    onSave: () -> Unit,
    onReusePrompt: (Boolean) -> Unit,
    onRemove: () -> Unit,
    onStop: () -> Unit,
    onResume: () -> Unit,
    onAbandon: () -> Unit
) {
    var promptExpanded by remember(task.id) { mutableStateOf(false) }
    val statusLabel = when (task.status) {
        ImageTaskStatus.RUNNING -> "生成中"
        ImageTaskStatus.PENDING -> "待继续查询"
        ImageTaskStatus.COMPLETED -> "已完成"
        ImageTaskStatus.FAILED -> "未完成"
    }
    val statusColor = when (task.status) {
        ImageTaskStatus.RUNNING -> MaterialTheme.colorScheme.primary
        ImageTaskStatus.PENDING, ImageTaskStatus.FAILED -> MaterialTheme.colorScheme.error
        ImageTaskStatus.COMPLETED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "#${task.id} · $statusLabel",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = statusColor,
                    modifier = Modifier.weight(1f)
                )
                Text(task.model, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                task.referenceThumbnail?.let { thumb ->
                    Image(
                        thumb.asImageBitmap(), "本次参考图缩略图",
                        Modifier.size(44.dp).clip(RoundedCornerShape(8.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(Modifier.weight(1f)) {
                    SelectionContainer {
                        Text(
                            task.prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = if (promptExpanded) Int.MAX_VALUE else 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (task.prompt.length > 90 || task.prompt.count { it == '\n' } >= 2) {
                        TextButton(
                            onClick = { promptExpanded = !promptExpanded },
                            contentPadding = PaddingValues(0.dp)
                        ) { Text(if (promptExpanded) "收起提示词" else "展开提示词") }
                    }
                }
            }

            when (task.status) {
                ImageTaskStatus.RUNNING -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(
                        task.statusText ?: "正在处理…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "熄屏后会尝试继续；系统允许通知时会显示状态。",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = onStop, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) {
                        Text("停止本机等待")
                    }
                }

                ImageTaskStatus.PENDING -> {
                    Text(
                        task.statusText ?: "原操作已保留，继续查询不会另建新任务。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(onClick = onResume, enabled = canStartMore) { Text("继续查询") }
                        TextButton(onClick = onAbandon) { Text("结束本地跟踪…") }
                    }
                    if (!canStartMore) {
                        Text(
                            "已有 ${ApiPodRules.MAX_CONCURRENT_TASKS} 个任务运行中，请稍后再继续查询",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                ImageTaskStatus.COMPLETED -> {
                    task.image?.let { image ->
                        Image(
                            bitmap = image.asImageBitmap(),
                            contentDescription = "第 ${task.id} 个生成结果",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 460.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPreview(image) }
                        )
                    }
                    val meta = buildString {
                        append("点击图片可全屏缩放")
                        task.costUsd?.let { append(" · 平台结算：$" + it.toString()) }
                        if (task.savedToGallery) append(" · 已保存到相册")
                    }
                    Text(meta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = onUseAsReference, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) { Text("继续编辑") }
                        TextButton(onClick = onSave, enabled = !saving, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) {
                            Text(if (saving) "保存中…" else if (task.savedToGallery) "再次保存" else "保存图片")
                        }
                        TextButton(onClick = { onReusePrompt(false) }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) { Text("复用提示词") }
                        TextButton(onClick = onRemove, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) { Text("移除") }
                    }
                }

                ImageTaskStatus.FAILED -> {
                    Text(
                        task.statusText ?: "生成失败",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = { onReusePrompt(task.referenceUsed) }, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) {
                            Text(if (task.referenceUsed) "填回图文" else "填回输入框")
                        }
                        TextButton(onClick = onRemove, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp)) { Text("移除") }
                    }
                }
            }
        }
    }
}

@Composable
private fun ImageRouteRadioList(
    selected: ApiPodImageRoute,
    enabled: Boolean,
    onSelect: (ApiPodImageRoute) -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ApiPodImageRoute.entries.forEach { route ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .selectable(
                        selected = route == selected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(route) }
                    )
                    .padding(vertical = 6.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.Top
            ) {
                RadioButton(
                    selected = route == selected,
                    onClick = null,
                    enabled = enabled
                )
                Column(Modifier.weight(1f).padding(start = 8.dp)) {
                    Text(route.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Text(
                        "文生图：${route.textModel} · 约 \$${route.textEstimate} ｜ 编辑：${route.editModel} · 约 \$${route.editEstimate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Full-screen local preview; does not upload or re-encode the original bitmap. */
@Composable
private fun ZoomableResultDialog(image: Bitmap, onDismiss: () -> Unit) {
    var scale by remember(image) { mutableFloatStateOf(1f) }
    var offset by remember(image) { mutableStateOf(Offset.Zero) }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = "生成图片全屏预览",
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
                    .pointerInput(image) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val next = (scale * zoom).coerceIn(1f, 5f)
                            scale = next
                            offset = if (next <= 1f) Offset.Zero else {
                                val maxX = size.width * (next - 1f) / 2f
                                val maxY = size.height * (next - 1f) / 2f
                                Offset(
                                    (offset.x + pan.x).coerceIn(-maxX, maxX),
                                    (offset.y + pan.y).coerceIn(-maxY, maxY)
                                )
                            }
                        }
                    }
                    .pointerInput(image) {
                        detectTapGestures(onDoubleTap = {
                            scale = if (scale > 1f) 1f else 2f
                            offset = Offset.Zero
                        })
                    }
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    }
            )
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
            ) { Text("关闭", color = Color.White) }
            Text(
                "双指缩放 · 拖动查看 · 双击切换大小",
                color = Color.White,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.align(Alignment.BottomCenter).padding(20.dp)
            )
        }
    }
}
