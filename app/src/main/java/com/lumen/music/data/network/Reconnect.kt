package com.lumen.music.data.network

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

suspend fun ConnectivityObserver.reloadAfterReconnect(
    failed: Flow<Boolean>,
    reload: () -> Unit,
) {
    var wasOnline = isOnline.value
    var owed = false
    combine(isOnline, failed.distinctUntilChanged()) { online, hasFailed -> online to hasFailed }
        .collect { (online, hasFailed) ->
            if (online && !wasOnline) owed = true
            wasOnline = online
            if (owed && online && hasFailed) {
                owed = false
                reload()
            }
        }
}

class SingleFlight<K : Any>(
    private val scope: CoroutineScope,
) {
    private val jobs = HashMap<K, Job>()

    fun launch(
        key: K,
        block: suspend () -> Unit,
    ): Job = jobs[key]?.takeIf { it.isActive } ?: scope.launch { block() }.also { jobs[key] = it }

    fun launchIfStillNeeded(
        key: K,
        needed: () -> Boolean,
        block: suspend () -> Unit,
    ): Job =
        scope.launch {
            jobs[key]?.join()
            if (needed()) launch(key, block).join()
        }
}
