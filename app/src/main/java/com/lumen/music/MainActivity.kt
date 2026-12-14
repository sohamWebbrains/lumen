package com.lumen.music

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.lumen.music.core.ui.permission.NotificationPermissionPrompt
import com.lumen.music.data.account.AccountLinker
import com.lumen.music.feature.shell.LumenApp
import com.lumen.music.navigation.LaunchRequests
import com.lumen.music.playback.PlayerController
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var playerController: PlayerController

    @Inject
    lateinit var accountLinker: AccountLinker

    @Inject
    lateinit var launchRequests: LaunchRequests

    private val notificationPrompt = NotificationPermissionPrompt(this)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        notificationPrompt.requestWhenPlaybackStarts(playerController.state)
        if (savedInstanceState == null) {
            accountLinker.handle(intent?.data)
            launchRequests.handle(intent)
        }
        setContent {
            LumenApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        accountLinker.handle(intent.data)
        launchRequests.handle(intent)
    }
}
