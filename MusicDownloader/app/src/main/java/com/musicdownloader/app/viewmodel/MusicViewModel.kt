package com.musicdownloader.app.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.musicdownloader.app.domain.YouTubeLink
import com.musicdownloader.app.processing.ImportedMp3
import com.musicdownloader.app.processing.MusicImportFailure
import com.musicdownloader.app.processing.MusicLinkImporter
import com.musicdownloader.app.processing.MusicStore
import com.musicdownloader.app.processing.YouTubeMusicImporter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MusicState(
    val link: String = "",
    val downloading: Boolean = false,
    val saving: Boolean = false,
    val title: String? = null,
    val saved: Uri? = null,
    val error: String? = null
) {
    val busy get() = downloading || saving
}

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val source: MusicLinkImporter = YouTubeMusicImporter(application)
    private val store = MusicStore(application)
    private val mutable = MutableStateFlow(MusicState())
    val state = mutable.asStateFlow()
    private var task: Job? = null
    private var pending: ImportedMp3? = null

    fun edit(link: String) {
        if (mutable.value.busy) return
        pending?.let { viewModelScope.launch(Dispatchers.IO) { it.discard() } }
        pending = null
        mutable.value = MusicState(link)
    }

    fun showError(message: String) {
        mutable.value = mutable.value.copy(error = message)
    }

    fun download() {
        val current = mutable.value
        if (current.busy || current.saved != null) return
        val url = YouTubeLink.normalize(current.link)
            ?: return showError("请粘贴 YouTube 单个视频或 Shorts 链接")
        task = viewModelScope.launch {
            try {
                if (pending == null) {
                    mutable.value = current.copy(downloading = true, error = null)
                    pending = source.importAudio(url)
                }
                val mp3 = requireNotNull(pending)
                mutable.value = current.copy(saving = true, title = mp3.name, error = null)
                val saved = store.save(mp3)
                pending = null
                mutable.value = current.copy(saved = saved, title = mp3.name, error = null)
                viewModelScope.launch(Dispatchers.IO) { mp3.discard() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MusicImportFailure) {
                showError(e.hint)
            } catch (_: Exception) {
                showError(if (pending != null) "保存失败，请检查手机存储空间和权限后重试"
                    else "下载失败，请检查网络和手机可用空间")
            } finally {
                mutable.value = mutable.value.copy(downloading = false, saving = false)
            }
        }
    }

    fun cancel() {
        if (mutable.value.downloading) task?.cancel()
    }
}
