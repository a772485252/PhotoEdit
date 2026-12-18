package com.musicdownloader.app

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.musicdownloader.app.ui.MusicScreen
import com.musicdownloader.app.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
    private val model: MusicViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by model.state.collectAsStateWithLifecycle()
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                if (it) model.download() else model.showError("需要存储权限才能保存 MP3")
            }
            val colors = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF82DACA))
                else lightColorScheme(primary = Color(0xFF006B5E))
            MaterialTheme(colorScheme = colors) {
                MusicScreen(state, model::edit, model::cancel, ::openAudio) {
                    if (Build.VERSION.SDK_INT <= 28 &&
                        checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else model.download()
                }
            }
        }
    }

    private fun openAudio(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "audio/mpeg")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        } catch (_: ActivityNotFoundException) {
            model.showError("没有可用播放器，可在文件管理器中查看音乐")
        }
    }
}
