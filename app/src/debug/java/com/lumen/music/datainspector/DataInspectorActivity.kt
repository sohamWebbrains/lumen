package com.lumen.music.datainspector

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lumen.music.core.designsystem.theme.LumenTheme
import com.lumen.music.core.ui.permission.NotificationPermissionPrompt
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
            LumenTheme {
                DataInspectorScreen(
                    state = state,
                    onRefresh = viewModel::refresh,
                    player = player,
                    onPlayBackToBack = viewModel::playBackToBack,
                    onTogglePlay = viewModel::togglePlayPause,
                    onSkip = viewModel::skipNext,
                )
            }
        }
    }
}
