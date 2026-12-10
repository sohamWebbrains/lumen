package com.lumen.music.data.local

import android.content.Context
import androidx.core.content.edit
import com.lumen.music.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeveloperSettings
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        private val fixtureModeState =
            MutableStateFlow(BuildConfig.FIXTURE_MODE_AVAILABLE && prefs.getBoolean(KEY_FIXTURE_MODE, false))

        val fixtureMode: StateFlow<Boolean> = fixtureModeState.asStateFlow()

        fun setFixtureMode(enabled: Boolean) {
            if (!BuildConfig.FIXTURE_MODE_AVAILABLE) return
            prefs.edit { putBoolean(KEY_FIXTURE_MODE, enabled) }
            fixtureModeState.value = enabled
        }

        private companion object {
            const val PREFS_NAME = "lumen_developer"
            const val KEY_FIXTURE_MODE = "fixture_mode"
        }
    }
