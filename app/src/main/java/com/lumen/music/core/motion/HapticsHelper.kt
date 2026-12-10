package com.lumen.music.core.motion

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

enum class LumenHaptic {
    Tick,
    Confirm,
    SegmentTick,
    Threshold,
    Reject,
}

fun View.performLumenHaptic(haptic: LumenHaptic) {
    val constant =
        when (haptic) {
            LumenHaptic.Tick -> {
                HapticFeedbackConstants.CLOCK_TICK
            }

            LumenHaptic.Confirm -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY
            }

            LumenHaptic.SegmentTick -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            }

            LumenHaptic.Threshold -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
            }

            LumenHaptic.Reject -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS
            }
        }
    performHapticFeedback(constant)
}

@Stable
class HapticsHelper(
    private val view: View,
) {
    fun perform(haptic: LumenHaptic) {
        view.performLumenHaptic(haptic)
    }
}

@Composable
fun rememberHaptics(): HapticsHelper {
    val view = LocalView.current
    return remember(view) { HapticsHelper(view) }
}
