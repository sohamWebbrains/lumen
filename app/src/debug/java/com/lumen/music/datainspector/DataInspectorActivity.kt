package com.lumen.music.datainspector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.core.designsystem.backdrop.LumenBackdrop
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.overlay.OverlayHost
import com.lumen.music.core.ui.permission.NotificationPermissionPrompt
import com.lumen.music.feature.settings.SourcesSettingsScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class DataInspectorActivity : ComponentActivity() {
    private val viewModel: DataInspectorViewModel by viewModels()
    private val notificationPrompt = NotificationPermissionPrompt(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        notificationPrompt.requestWhenPlaybackStarts(viewModel.playerState)
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            val player by viewModel.playerState.collectAsStateWithLifecycle()
            var showSettings by rememberSaveable { mutableStateOf(false) }
            LumenTheme {
                if (showSettings) {
                    BackHandler { showSettings = false }
                    OverlayHost {
                        Box(Modifier.fillMaxSize()) {
                            LumenBackdrop(Modifier.fillMaxSize())
                            SourcesSettingsScreen(onBack = { showSettings = false })
                        }
                    }
                } else {
                    DataInspectorScreen(
                        state = state,
                        onRefresh = viewModel::refresh,
                        player = player,
                        onPlayBackToBack = viewModel::playBackToBack,
                        onTogglePlay = viewModel::togglePlayPause,
                        onSkip = viewModel::skipNext,
                        onProbe = viewModel::probeSources,
                        onSourceSettings = { showSettings = true },
                    )
                }
            }
        }
    }
}
