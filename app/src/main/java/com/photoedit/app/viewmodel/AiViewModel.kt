package com.photoedit.app.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.photoedit.app.ai.AiSettingsStore
import com.photoedit.app.ai.ApiPodClient
import com.photoedit.app.ai.ApiPodException
import com.photoedit.app.ai.ApiPodOperation
import com.photoedit.app.domain.AiRules
import com.photoedit.app.domain.ApiPodImageRoute
import com.photoedit.app.domain.ApiPodRules
import com.photoedit.app.processing.GalleryWriter
import com.photoedit.app.processing.GenerationForegroundService
import com.photoedit.app.processing.ImageProcessor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class ImageTaskStatus { RUNNING, PENDING, COMPLETED, FAILED }

data class ImageTask(
    val id: Long,
    val prompt: String,
    val referenceThumbnail: Bitmap? = null,
    val referenceUsed: Boolean,
    val model: String,
    val estimateUsd: String,
    val status: ImageTaskStatus,
    val statusText: String? = null,
    val image: Bitmap? = null,
    val costUsd: Double? = null,
    val savedToGallery: Boolean = false
)

// Token is in volatile ViewModel memory; never save UI state into a Bundle or logs.
data class AiUiState(
    val apiPodKey: String = "",
    val imageRoute: ApiPodImageRoute = ApiPodImageRoute.Z_IMAGE_QWEN,
    val prompt: String = "",
    val reference: Bitmap? = null,
    val referenceLabel: String? = null,
    val tasks: List<ImageTask> = emptyList(),
    val savingTaskIds: Set<Long> = emptySet(),
    val initializing: Boolean = true,
    val loadingReference: Boolean = false,
    val message: String? = null
) {
    val runningCount: Int get() = tasks.count { it.status == ImageTaskStatus.RUNNING }
    val pendingCount: Int get() = tasks.count { it.status == ImageTaskStatus.PENDING }
    val canEditKey: Boolean get() = !initializing && runningCount == 0 && pendingCount == 0
}

class AiViewModel(application: Application) : AndroidViewModel(application) {
    private val apiPodClient = ApiPodClient()
    private val apiPodSettings = AiSettingsStore(application, "apipod_private")
    private val imagePreferences = application.getSharedPreferences("image_preferences", android.content.Context.MODE_PRIVATE)
    private val processor = ImageProcessor(application)
    private val gallery = GalleryWriter(application)
    private val pendingOperations = mutableMapOf<Long, ApiPodOperation>()
    private val activeJobs = mutableMapOf<Long, Job>()
    private val taskReferences = mutableMapOf<Long, Bitmap>()
    private var activeForegroundTasks = 0
    private var nextTaskId = 1L

    private val _state = MutableStateFlow(AiUiState())
    val uiState = _state.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val (_, apiPodKey) = withContext(Dispatchers.IO) { apiPodSettings.load() }
                val route = ApiPodRules.restoreRoute(
                    imagePreferences.getString("apipod_image_route", null),
                    imagePreferences.getBoolean("apipod_pro", false)
                )
                _state.update { it.copy(apiPodKey = apiPodKey, imageRoute = route, initializing = false) }
            } catch (error: Exception) {
                val safe = if (error is IllegalArgumentException || error is java.io.IOException) error.message else "读取本地设置失败"
                _state.update { it.copy(initializing = false, message = safe ?: "读取本地设置失败") }
            }
        }
    }

    fun apiPodKey(value: String) {
        if (_state.value.canEditKey) _state.update { it.copy(apiPodKey = value.trim()) }
    }

    fun selectImageRoute(route: ApiPodImageRoute) {
        if (!_state.value.initializing) {
            _state.update { it.copy(imageRoute = route) }
            imagePreferences.edit()
                .putString("apipod_image_route", route.name)
                .putBoolean("apipod_pro", route == ApiPodImageRoute.Z_IMAGE_PRO_QWEN)
                .apply()
        }
    }

    fun saveApiPodKey() {
        val state = _state.value
        if (!state.canEditKey) return
        val key = state.apiPodKey
        viewModelScope.launch {
            try {
                ApiPodRules.validateKey(key)
                withContext(Dispatchers.IO) { apiPodSettings.save(AiRules.DEFAULT_ACCOUNT, key) }
                _state.update { it.copy(message = "APIPod Key 已加密保存；尚未验证余额和地区资格") }
            } catch (error: Exception) {
                val safe = if (error is IllegalArgumentException || error is java.io.IOException) error.message else "保存 Key 失败"
                _state.update { it.copy(message = safe ?: "保存 Key 失败") }
            }
        }
    }

    fun clearApiPodKey() {
        if (!_state.value.canEditKey) return
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { apiPodSettings.clear() }
                _state.update { it.copy(apiPodKey = "", message = "已清除 APIPod Key") }
            } catch (error: Exception) {
                val safe = if (error is IllegalArgumentException || error is java.io.IOException) error.message else "清除 Key 失败"
                _state.update { it.copy(message = safe ?: "清除 Key 失败") }
            }
        }
    }

    fun prompt(value: String) {
        if (!_state.value.initializing) _state.update { it.copy(prompt = value.take(4000)) }
    }

    fun selectReference(uri: Uri?) {
        if (uri == null || _state.value.initializing || _state.value.loadingReference) return
        _state.update { it.copy(loadingReference = true, message = null) }
        viewModelScope.launch {
            try {
                val bitmap = processor.load(uri)
                _state.update { it.copy(reference = bitmap, referenceLabel = "已选参考图", message = "参考图已加载，点击生成才上传") }
            } catch (error: Exception) {
                val safe = if (error is IllegalArgumentException || error is java.io.IOException) error.message else "参考图读取失败"
                _state.update { it.copy(message = safe ?: "参考图读取失败") }
            } catch (_: OutOfMemoryError) {
                _state.update { it.copy(message = "内存不足，请使用较小的参考图") }
            } finally {
                _state.update { it.copy(loadingReference = false) }
            }
        }
    }

    fun removeReference() {
        if (!_state.value.loadingReference) _state.update { it.copy(reference = null, referenceLabel = null) }
    }

    fun useTaskAsReference(taskId: Long) {
        val task = _state.value.tasks.firstOrNull { it.id == taskId } ?: return
        val image = task.image ?: return
        _state.update { it.copy(reference = image, referenceLabel = "参考：#${task.id} 结果", message = "已将 #${task.id} 设为参考图，输入修改要求后点击生成") }
    }

    fun reusePrompt(taskId: Long, includeReference: Boolean = false) {
        val task = _state.value.tasks.firstOrNull { it.id == taskId } ?: return
        val restoredRef = if (includeReference) taskReferences[taskId] else null
        _state.update {
            it.copy(
                prompt = task.prompt.take(4000),
                reference = restoredRef ?: it.reference,
                referenceLabel = if (restoredRef != null) "已恢复 #${task.id} 参考图" else it.referenceLabel,
                message = if (restoredRef != null) "已将 #${task.id} 的提示词和参考图填回输入框" else null
            )
        }
    }

    fun removeTask(taskId: Long) {
        val task = _state.value.tasks.firstOrNull { it.id == taskId } ?: return
        if (task.status == ImageTaskStatus.RUNNING || task.status == ImageTaskStatus.PENDING) return
        taskReferences.remove(taskId)
        _state.update { it.copy(tasks = it.tasks.filterNot { item -> item.id == taskId }) }
    }

    fun clearFinishedTasks() {
        val state = _state.value
        val kept = state.tasks.filter { it.status == ImageTaskStatus.RUNNING || it.status == ImageTaskStatus.PENDING }
        val keptIds = kept.map { it.id }.toSet()
        taskReferences.keys.retainAll(keptIds)
        if (kept.isEmpty()) {
            nextTaskId = 1L
            _state.update { it.copy(tasks = emptyList(), prompt = "", reference = null, referenceLabel = null, message = null) }
        } else {
            _state.update { it.copy(tasks = kept, message = "已清空已完成与失败记录；进行中和待查询任务已保留") }
        }
    }

    fun generate() {
        val state = _state.value
        if (state.initializing || state.loadingReference) return
        if (activeJobs.size >= ApiPodRules.MAX_CONCURRENT_TASKS) {
            _state.update { it.copy(message = "同时最多运行 ${ApiPodRules.MAX_CONCURRENT_TASKS} 个任务，请等任一任务完成或停止等待后再提交") }
            return
        }
        val trimmedPrompt = state.prompt.trim()
        try {
            ApiPodRules.validateKey(state.apiPodKey)
            ApiPodRules.validatePrompt(trimmedPrompt)
        } catch (error: IllegalArgumentException) {
            _state.update { it.copy(message = error.message ?: "请检查 Key 与提示词") }
            return
        }
        if (!acquireForeground()) {
            _state.update { it.copy(message = "无法启动后台生成服务，请保持应用在前台后重试") }
            return
        }

        val taskId = nextTaskId++
        val reference = state.reference
        if (reference != null) taskReferences[taskId] = reference
        val hasReference = reference != null
        val routeSnapshot = state.imageRoute
        val model = ApiPodRules.model(routeSnapshot, hasReference)
        val estimate = ApiPodRules.estimate(routeSnapshot, hasReference)
        val keySnapshot = state.apiPodKey
        val thumb = reference?.let { createThumbnail(it) }

        val task = ImageTask(
            id = taskId,
            prompt = trimmedPrompt,
            referenceThumbnail = thumb,
            referenceUsed = hasReference,
            model = model,
            estimateUsd = estimate,
            status = ImageTaskStatus.RUNNING,
            statusText = "正在准备提交…"
        )
        _state.update {
            it.copy(
                tasks = it.tasks + task,
                prompt = "",
                reference = null,
                referenceLabel = null,
                message = null
            )
        }

        activeJobs[taskId] = viewModelScope.launch {
            try {
                val operation = apiPodClient.prepare(keySnapshot, trimmedPrompt, reference, routeSnapshot)
                pendingOperations[taskId] = operation
                executeOperation(taskId, operation)
            } catch (error: CancellationException) {
                handleTaskCancellation(taskId)
                throw error
            } catch (error: Throwable) {
                handleTaskError(taskId, error)
            } finally {
                activeJobs.remove(taskId)
                releaseForeground()
            }
        }
    }

    fun resumeTask(taskId: Long) {
        val operation = pendingOperations[taskId] ?: return
        if (activeJobs.containsKey(taskId)) return
        if (activeJobs.size >= ApiPodRules.MAX_CONCURRENT_TASKS) {
            _state.update { it.copy(message = "同时最多运行 ${ApiPodRules.MAX_CONCURRENT_TASKS} 个任务，请先等任一任务结束") }
            return
        }
        if (!acquireForeground()) {
            _state.update { it.copy(message = "无法启动后台生成服务，请保持应用在前台后重试") }
            return
        }
        updateTask(taskId) { it.copy(status = ImageTaskStatus.RUNNING, statusText = "正在继续查询原任务…") }
        activeJobs[taskId] = viewModelScope.launch {
            try {
                executeOperation(taskId, operation)
            } catch (error: CancellationException) {
                handleTaskCancellation(taskId)
                throw error
            } catch (error: Throwable) {
                handleTaskError(taskId, error)
            } finally {
                activeJobs.remove(taskId)
                releaseForeground()
            }
        }
    }

    fun stopTask(taskId: Long) {
        val job = activeJobs[taskId] ?: return
        updateTask(taskId) { it.copy(statusText = "正在停止本机等待…") }
        job.cancel()
    }

    fun abandonTask(taskId: Long) {
        if (activeJobs.containsKey(taskId)) return
        pendingOperations.remove(taskId)
        taskReferences.remove(taskId)
        updateTask(taskId) {
            it.copy(
                status = ImageTaskStatus.FAILED,
                statusText = "已结束本机跟踪；没有取消平台任务，可能继续计费，请先在控制台核对结果"
            )
        }
    }

    fun saveTaskImage(taskId: Long) {
        val state = _state.value
        if (taskId in state.savingTaskIds) return
        val image = state.tasks.firstOrNull { it.id == taskId }?.image ?: return
        _state.update { it.copy(savingTaskIds = it.savingTaskIds + taskId) }
        viewModelScope.launch {
            try {
                gallery.saveImage(image)
                updateTask(taskId) { it.copy(savedToGallery = true) }
                _state.update { it.copy(message = "#$taskId 图片已保存到相册（PhotoEdit）") }
            } catch (error: Exception) {
                val safe = if (error is IllegalArgumentException || error is java.io.IOException) error.message else "保存图片失败，请重试"
                _state.update { it.copy(message = safe ?: "保存图片失败，请重试") }
            } finally {
                _state.update { it.copy(savingTaskIds = it.savingTaskIds - taskId) }
            }
        }
    }

    fun permissionDenied() {
        _state.update { it.copy(message = "保存需要存储权限，请允许后重试") }
    }

    private suspend fun executeOperation(taskId: Long, operation: ApiPodOperation) {
        val result = apiPodClient.run(operation) { progress ->
            updateTask(taskId) { it.copy(statusText = progress) }
        }
        pendingOperations.remove(taskId)
        taskReferences.remove(taskId)
        updateTask(taskId) {
            it.copy(
                status = ImageTaskStatus.COMPLETED,
                statusText = null,
                image = result.image,
                costUsd = result.costUsd
            )
        }
    }

    private fun handleTaskCancellation(taskId: Long) {
        val hasPending = pendingOperations.containsKey(taskId)
        updateTask(taskId) {
            it.copy(
                status = if (hasPending) ImageTaskStatus.PENDING else ImageTaskStatus.FAILED,
                statusText = if (hasPending) {
                    "已停止本机等待；平台任务可能继续并计费，可继续查询原操作"
                } else {
                    "已取消本地准备"
                }
            )
        }
    }

    private fun handleTaskError(taskId: Long, error: Throwable) {
        when (error) {
            is ApiPodException -> {
                if (error.definitive || error.terminal) {
                    pendingOperations.remove(taskId)
                    updateTask(taskId) { it.copy(status = ImageTaskStatus.FAILED, statusText = error.message ?: "生成失败") }
                } else {
                    val hasPending = pendingOperations.containsKey(taskId)
                    updateTask(taskId) {
                        it.copy(
                            status = if (hasPending) ImageTaskStatus.PENDING else ImageTaskStatus.FAILED,
                            statusText = error.message ?: "请求异常；原操作已保留"
                        )
                    }
                }
            }
            is SocketTimeoutException -> {
                val hasPending = pendingOperations.containsKey(taskId)
                updateTask(taskId) {
                    it.copy(
                        status = if (hasPending) ImageTaskStatus.PENDING else ImageTaskStatus.FAILED,
                        statusText = "请求超时，结果未知。请检查控制台用量或继续查询原任务；未自动重试。"
                    )
                }
            }
            is UnknownHostException -> {
                val hasPending = pendingOperations.containsKey(taskId)
                updateTask(taskId) {
                    it.copy(
                        status = if (hasPending) ImageTaskStatus.PENDING else ImageTaskStatus.FAILED,
                        statusText = "无法连接所选平台，请检查网络；已有平台任务可继续查询"
                    )
                }
            }
            is OutOfMemoryError -> {
                val hasPending = pendingOperations.containsKey(taskId)
                updateTask(taskId) {
                    it.copy(
                        status = if (hasPending) ImageTaskStatus.PENDING else ImageTaskStatus.FAILED,
                        statusText = if (hasPending) "内存不足，请移除旧图后继续查询原任务" else "内存不足，请使用较小的图片"
                    )
                }
            }
            else -> {
                val safe = if (error is IllegalArgumentException || error is java.io.IOException) error.message else "操作失败，请检查设置后重试"
                val hasPending = pendingOperations.containsKey(taskId)
                updateTask(taskId) {
                    it.copy(
                        status = if (hasPending) ImageTaskStatus.PENDING else ImageTaskStatus.FAILED,
                        statusText = safe ?: "操作失败，请重试"
                    )
                }
            }
        }
    }

    private fun updateTask(taskId: Long, transform: (ImageTask) -> ImageTask) {
        _state.update { current ->
            current.copy(tasks = current.tasks.map { if (it.id == taskId) transform(it) else it })
        }
    }

    private fun acquireForeground(): Boolean {
        val nextCount = activeForegroundTasks + 1
        return try {
            GenerationForegroundService.start(getApplication(), nextCount)
            activeForegroundTasks = nextCount
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun releaseForeground() {
        activeForegroundTasks = (activeForegroundTasks - 1).coerceAtLeast(0)
        if (activeForegroundTasks == 0) {
            GenerationForegroundService.stop(getApplication())
        } else {
            runCatching { GenerationForegroundService.updateCount(getApplication(), activeForegroundTasks) }
        }
    }

    private fun createThumbnail(source: Bitmap): Bitmap {
        val maxSide = maxOf(source.width, source.height)
        if (maxSide <= 160) return source
        val scale = 160f / maxSide
        return Bitmap.createScaledBitmap(
            source,
            (source.width * scale).toInt().coerceAtLeast(1),
            (source.height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
}
