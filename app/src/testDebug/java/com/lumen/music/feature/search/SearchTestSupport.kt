package com.lumen.music.feature.search

import androidx.compose.ui.platform.AndroidUiDispatcher
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.EmptyCoroutineContext

private val ScheduledFlags = listOf("scheduledTrampolineDispatch", "scheduledFrameDispatch")

fun reviveSharedUiDispatcher() {
    val dispatcher = AndroidUiDispatcher.Main[ContinuationInterceptor] as AndroidUiDispatcher
    ScheduledFlags.forEach { name ->
        AndroidUiDispatcher::class.java
            .getDeclaredField(name)
            .apply { isAccessible = true }
            .setBoolean(dispatcher, false)
    }
    dispatcher.dispatch(EmptyCoroutineContext) {}
}
