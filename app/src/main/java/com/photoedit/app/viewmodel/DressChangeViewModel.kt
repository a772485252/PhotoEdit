package com.photoedit.app.viewmodel

import android.net.Uri
import android.app.Application
import android.provider.OpenableColumns
import com.photoedit.app.processing.decodeMusic
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.photoedit.app.processing.DressChangeAudioMuxer
import com.photoedit.app.processing.DressChangeVideoExporter
import com.photoedit.app.processing.DressChangeVideoSaver
import java.io.File
import kotlinx.coroutines.launch
import com.photoedit.app.domain.DressChangePlanner
import com.photoedit.app.domain.DressChangeTimeline
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SelectedMusic(val uri: Uri, val name: String, val startSeconds: String = "")

data class DressChangeUiState(
    val music: SelectedMusic? = null,
    val photos: List<Uri> = emptyList(),
    val timeline: DressChangeTimeline? = null,
    val message: String? = null,
    val exporting: Boolean = false,
    val progress: Int = 0,
    val videoPath: String? = null,
    val saving: Boolean = false,
    val savedVideoUri: Uri? = null
) {
    val busy get() = exporting || saving
}

class DressChangeViewModel(application: Application) : AndroidViewModel(application) {
    private val exporter = DressChangeVideoExporter(application)
    private val saver = DressChangeVideoSaver(application)
    private val mutableState = MutableStateFlow(DressChangeUiState())
    val uiState = mutableState.asStateFlow()

    fun selectPhotos(uris: List<Uri>) {
        if (uris.isEmpty() || mutableState.value.busy) return
        val selected = uris.distinct().take(30)
        mutableState.value = DressChangeUiState(
            music = mutableState.value.music,
            photos = selected,
            timeline = if (selected.size >= 2) DressChangePlanner.plan(selected.size) else null,
            message = if (selected.size < 2) "至少选择两张照片" else if (uris.size > 30) "最多使用 30 张照片" else null
        )
    }

    fun selectMusic(uri: Uri?) {
        val state = mutableState.value
        if (state.busy) return
        updateMusic(uri?.let { SelectedMusic(it, "本地音乐") })
        if (uri == null) return
        viewModelScope.launch {
            val name = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.query(
                        uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
                    )?.use { if (it.moveToFirst()) it.getString(0) else null }
                }.getOrNull()
            }
            val current = mutableState.value
            val music = current.music ?: return@launch
            if (music.uri == uri && !name.isNullOrBlank()) {
                mutableState.value = current.copy(music = music.copy(name = name))
            }
        }
    }

    fun setStartSeconds(value: String) {
        val state = mutableState.value
        val music = state.music ?: return
        if (state.busy || value.any { it !in '0'..'9' }) return
        updateMusic(music.copy(startSeconds = value))
    }

    private fun updateMusic(music: SelectedMusic?) {
        mutableState.value = mutableState.value.copy(
            music = music, videoPath = null, savedVideoUri = null, message = null, progress = 0
        )
    }

    fun move(from: Int, to: Int) {
        val current = mutableState.value
        if (current.busy || from !in current.photos.indices || to !in current.photos.indices || from == to) return
        val photos = current.photos.toMutableList().apply { add(to, removeAt(from)) }
        mutableState.value = current.copy(photos = photos, videoPath = null, savedVideoUri = null, message = null)
    }

    fun export() {
        val current = mutableState.value
        val timeline = current.timeline ?: return
        if (current.busy) return
        mutableState.value = current.copy(exporting = true, progress = 0, videoPath = null, savedVideoUri = null, message = null)
        viewModelScope.launch {
            try {
                val clip = current.music?.let {
                    val seconds = it.startSeconds.ifEmpty { "0" }.toIntOrNull() ?: error("请检查起播秒数")
                    withContext(Dispatchers.IO) {
                        decodeMusic(getApplication<Application>(), it.uri, seconds, timeline.durationMs)
                    }
                }
                val silent = exporter.export(current.photos, timeline) { percent ->
                    mutableState.value = mutableState.value.copy(progress = percent * 85 / 100)
                }
                val output = if (clip == null) silent else withContext(Dispatchers.IO) {
                    try {
                        DressChangeAudioMuxer.addMusic(silent, timeline, clip)
                    } finally {
                        silent.delete()
                    }
                }
                mutableState.value = mutableState.value.copy(videoPath = output.absolutePath, progress = 100, message = "视频已生成，可预览或保存")
            } catch (e: Exception) {
                mutableState.value = mutableState.value.copy(message = "视频生成失败：${e.localizedMessage ?: "请重试"}")
            } finally {
                mutableState.value = mutableState.value.copy(exporting = false)
            }
        }
    }

    fun saveVideo() {
        val state = mutableState.value
        val path = state.videoPath ?: return
        if (state.busy) return
        mutableState.value = state.copy(saving = true, message = null)
        viewModelScope.launch {
            try {
                val uri = saver.save(File(path))
                mutableState.value = mutableState.value.copy(savedVideoUri = uri, message = "视频已保存到手机相册")
            } catch (error: Exception) {
                mutableState.value = mutableState.value.copy(message = "保存失败：${error.localizedMessage ?: "请重试"}")
            } finally {
                mutableState.value = mutableState.value.copy(saving = false)
            }
        }
    }

    fun remove(index: Int) {
        val current = mutableState.value
        if (current.busy || index !in current.photos.indices) return
        val photos = current.photos.toMutableList().apply { removeAt(index) }
        mutableState.value = current.copy(
            photos = photos,
            videoPath = null,
            savedVideoUri = null,
            timeline = if (photos.size >= 2) DressChangePlanner.plan(photos.size) else null,
            message = if (photos.size < 2) "至少选择两张照片" else null
        )
    }
}
