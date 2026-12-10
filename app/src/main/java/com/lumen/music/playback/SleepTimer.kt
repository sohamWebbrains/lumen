package com.lumen.music.playback

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SleepOption(
    val minutes: Int?,
) {
    Five(5),
    Fifteen(15),
    Thirty(30),
    FortyFive(45),
    Hour(60),
    EndOfTrack(null),
}

data class SleepTimerState(
    val option: SleepOption? = null,
    val totalMs: Long = 0,
    val remainingMs: Long = 0,
    val fading: Boolean = false,
) {
    val active: Boolean get() = option != null
    val fraction: Float get() =
        if (totalMs > 0) {
            (remainingMs.toFloat() / totalMs).coerceIn(0f, 1f)
        } else if (active) {
            1f
        } else {
            0f
        }
}

interface SleepTarget {
    var volume: Float

    fun pause()

    fun pauseAtEndOfTrack(enabled: Boolean)
}

class SleepTimer(
    private val scope: CoroutineScope,
    private val now: () -> Long,
    private val tickMs: Long = TICK_MS,
    private val fadeMs: Long = FADE_MS,
) {
    private val mutableState = MutableStateFlow(SleepTimerState())
    private var target: SleepTarget? = null
    private var job: Job? = null
    private var restoreVolume: Float? = null

    val state: StateFlow<SleepTimerState> = mutableState.asStateFlow()

    fun attach(target: SleepTarget) {
        this.target = target
        if (mutableState.value.option == SleepOption.EndOfTrack) target.pauseAtEndOfTrack(true)
    }

    fun detach(target: SleepTarget) {
        if (this.target === target) this.target = null
    }

    fun start(option: SleepOption) {
        stop()
        val minutes = option.minutes
        if (minutes == null) {
            mutableState.value = SleepTimerState(option)
            target?.pauseAtEndOfTrack(true)
            return
        }
        val total = minutes * MS_PER_MINUTE
        val deadline = now() + total
        mutableState.value = SleepTimerState(option, total, total)
        val fadeStart = deadline - fadeMs.coerceAtMost(total)
        job =
            scope.launch {
                while (true) {
                    val untilFade = fadeStart - now()
                    if (untilFade <= 0) break
                    mutableState.value = mutableState.value.copy(remainingMs = deadline - now())
                    delay(minOf(untilFade, tickMs))
                }
                mutableState.value = mutableState.value.copy(remainingMs = (deadline - now()).coerceAtLeast(0), fading = true)
                fadeOutAndPause(deadline)
                finish()
            }
    }

    fun cancel() {
        stop()
        mutableState.value = SleepTimerState()
    }

    fun onTrackEnded() {
        if (mutableState.value.option != SleepOption.EndOfTrack) return
        target?.pauseAtEndOfTrack(false)
        mutableState.value = SleepTimerState()
    }

    private suspend fun fadeOutAndPause(deadline: Long) {
        val start = target?.volume ?: 1f
        restoreVolume = start
        val duration = (deadline - now()).coerceAtLeast(0)
        val steps = (duration / FADE_STEP_MS).toInt().coerceAtLeast(1)
        for (step in 1..steps) {
            delay(duration / steps)
            target?.volume = start * (1f - step.toFloat() / steps)
            mutableState.value = mutableState.value.copy(remainingMs = (deadline - now()).coerceAtLeast(0))
        }
        target?.pause()
    }

    private fun finish() {
        restoreVolume?.let { volume -> target?.volume = volume }
        restoreVolume = null
        job = null
        mutableState.value = SleepTimerState()
    }

    private fun stop() {
        job?.cancel()
        job = null
        restoreVolume?.let { volume -> target?.volume = volume }
        restoreVolume = null
        if (mutableState.value.option == SleepOption.EndOfTrack) target?.pauseAtEndOfTrack(false)
    }

    companion object {
        const val TICK_MS = 1_000L
        const val FADE_MS = 10_000L
        const val FADE_STEP_MS = 250L
        const val MS_PER_MINUTE = 60_000L
    }
}
