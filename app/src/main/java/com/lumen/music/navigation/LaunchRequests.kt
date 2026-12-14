package com.lumen.music.navigation

import android.content.Context
import android.content.Intent
import com.lumen.music.MainActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

enum class LaunchRequest {
    WhatsNew,
}

@Singleton
class LaunchRequests
    @Inject
    constructor() {
        private val mutablePending = MutableStateFlow<LaunchRequest?>(null)
        val pending: StateFlow<LaunchRequest?> = mutablePending.asStateFlow()

        fun handle(intent: Intent?) {
            if (intent == null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
            val name = intent.getStringExtra(EXTRA_REQUEST) ?: return
            mutablePending.value = LaunchRequest.entries.firstOrNull { it.name == name }
        }

        fun consumed() {
            mutablePending.value = null
        }

        companion object {
            private const val EXTRA_REQUEST = "com.lumen.music.LAUNCH_REQUEST"

            fun whatsNewIntent(context: Context): Intent =
                Intent(context, MainActivity::class.java)
                    .putExtra(EXTRA_REQUEST, LaunchRequest.WhatsNew.name)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
    }
