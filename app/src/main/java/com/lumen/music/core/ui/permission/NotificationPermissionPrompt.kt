package com.lumen.music.core.ui.permission

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.lumen.music.playback.PlayerUiState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class NotificationPermissionPrompt(
    private val activity: ComponentActivity,
) {
    private val prefs by lazy { activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    private val launcher = activity.registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    fun requestWhenPlaybackStarts(state: StateFlow<PlayerUiState>) {
        if (!needsRequest()) return
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.STARTED) {
                state.first { it.isPlaying }
                requestIfNeeded()
            }
        }
    }

    fun requestIfNeeded() {
        if (!needsRequest()) return
        prefs.edit { putBoolean(KEY_ASKED, true) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun needsRequest(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val granted =
            ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return !granted && !prefs.getBoolean(KEY_ASKED, false)
    }

    private companion object {
        const val PREFS = "lumen_permissions"
        const val KEY_ASKED = "notifications_asked"
    }
}
