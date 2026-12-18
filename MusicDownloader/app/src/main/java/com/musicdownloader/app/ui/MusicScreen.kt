package com.musicdownloader.app.ui

import android.net.Uri
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.musicdownloader.app.viewmodel.MusicState

@Composable
fun MusicScreen(
    state: MusicState,
    onEdit: (String) -> Unit,
    onCancel: () -> Unit,
    onPlay: (Uri) -> Unit,
    onDownload: () -> Unit
) {
    val focus = LocalFocusManager.current
    val button = Modifier.fillMaxWidth().heightIn(min = 48.dp)
    Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
                .verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("音乐下载", style = MaterialTheme.typography.headlineMedium)
            Text("YouTube  ·  MP3  ·  192 kbps", color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = state.link, onValueChange = onEdit, modifier = Modifier.fillMaxWidth(),
                label = { Text("视频链接") }, placeholder = { Text("粘贴 YouTube 或 Shorts 链接") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                enabled = !state.busy, minLines = 2, maxLines = 4
            )
            Text("请仅下载有权使用的内容。下载期间请保持应用打开。",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            when {
                state.busy -> {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text(if (state.downloading) "正在下载并转换音频…" else "正在保存到音乐库…")
                    if (state.downloading) OutlinedButton(onClick = onCancel, modifier = button) { Text("取消下载") }
                }
                state.saved != null -> {
                    OutlinedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(state.title.orEmpty(), style = MaterialTheme.typography.titleMedium)
                            Text(if (Build.VERSION.SDK_INT >= 29) "已保存到 Music/音乐下载" else "已保存到系统音乐库")
                        }
                    }
                    Button(onClick = { onPlay(state.saved) }, modifier = button) { Text("播放音乐") }
                    OutlinedButton(onClick = { onEdit("") }, modifier = button) { Text("下载下一首") }
                }
                else -> Button(
                    onClick = { focus.clearFocus(); onDownload() },
                    enabled = state.link.isNotBlank(), modifier = button
                ) { Text(if (state.title == null) "下载并保存 MP3" else "重新保存 MP3") }
            }
        }
    }
}
