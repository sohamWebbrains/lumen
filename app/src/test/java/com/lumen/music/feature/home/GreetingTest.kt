package com.lumen.music.feature.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalTime

class GreetingTest {
    @Test
    fun given_timesOfDay_when_greeting_then_matchesPeriod() {
        assertThat(Greeting.at(LocalTime.of(5, 0))).isEqualTo(Greeting.Morning)
        assertThat(Greeting.at(LocalTime.of(11, 59))).isEqualTo(Greeting.Morning)
        assertThat(Greeting.at(LocalTime.of(12, 0))).isEqualTo(Greeting.Afternoon)
        assertThat(Greeting.at(LocalTime.of(17, 30))).isEqualTo(Greeting.Evening)
        assertThat(Greeting.at(LocalTime.of(22, 0))).isEqualTo(Greeting.Night)
        assertThat(Greeting.at(LocalTime.of(3, 0))).isEqualTo(Greeting.Night)
    }
}
