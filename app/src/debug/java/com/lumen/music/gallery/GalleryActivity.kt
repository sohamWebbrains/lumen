package com.lumen.music.gallery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.lumen.music.BuildConfig
import com.lumen.music.data.local.DeveloperSettings
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class GalleryActivity : ComponentActivity() {
    @Inject
    lateinit var developerSettings: DeveloperSettings

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            val fixtureMode by developerSettings.fixtureMode.collectAsState()
            GalleryApp(
                fixtureMode = fixtureMode,
                fixtureModeAvailable = BuildConfig.FIXTURE_MODE_AVAILABLE,
                onFixtureModeChange = developerSettings::setFixtureMode,
            )
        }
    }
}
