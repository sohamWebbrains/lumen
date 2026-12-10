package com.lumen.music.feature.home

import androidx.annotation.StringRes
import com.lumen.music.R
import java.time.LocalTime

enum class Greeting(
    @param:StringRes val label: Int,
) {
    Morning(R.string.greeting_morning),
    Afternoon(R.string.greeting_afternoon),
    Evening(R.string.greeting_evening),
    Night(R.string.greeting_night),
    ;

    companion object {
        private const val MORNING_START = 5
        private const val AFTERNOON_START = 12
        private const val EVENING_START = 17
        private const val NIGHT_START = 22

        fun at(time: LocalTime): Greeting =
            when (time.hour) {
                in MORNING_START until AFTERNOON_START -> Morning
                in AFTERNOON_START until EVENING_START -> Afternoon
                in EVENING_START until NIGHT_START -> Evening
                else -> Night
            }
    }
}
