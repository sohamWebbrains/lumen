package com.lumen.music.data.repository

import com.google.common.truth.Truth.assertThat
import com.lumen.music.testutil.MutableClock
import kotlinx.coroutines.test.runTest
import org.junit.Test
import java.time.Duration

class RecentPagesTest {
    private val clock = MutableClock()
    private val pages = RecentPages(clock, ttl = Duration.ofMinutes(10), maxEntries = 2)
    private var loads = 0

    private suspend fun open(key: String): String = pages.remember(key) { "$key ${++loads}" }

    @Test
    fun given_pageOpenedTwice_when_stillFresh_then_loadedOnce() =
        runTest {
            assertThat(open("a")).isEqualTo("a 1")
            assertThat(open("a")).isEqualTo("a 1")
        }

    @Test
    fun given_pageTooOld_when_reopened_then_loadedAgain() =
        runTest {
            open("a")
            clock.advanceMillis(Duration.ofMinutes(11).toMillis())

            assertThat(open("a")).isEqualTo("a 2")
        }

    @Test
    fun given_refreshAsked_when_stillFresh_then_loadedAgainAndKept() =
        runTest {
            open("a")

            assertThat(pages.remember("a", refresh = true) { "newer" }).isEqualTo("newer")
            assertThat(open("a")).isEqualTo("newer")
        }

    @Test
    fun given_tooManyPages_when_added_then_leastRecentIsDropped() =
        runTest {
            open("a")
            open("b")
            open("a")
            open("c")

            assertThat(open("a")).isEqualTo("a 1")
            assertThat(open("b")).isEqualTo("b 4")
        }

    @Test
    fun given_emptyAnswer_when_reopened_then_askedAgain() =
        runTest {
            repeat(2) { pages.remember<List<String>>("k", worthKeeping = { it.isNotEmpty() }) { emptyList<String>().also { loads++ } } }

            assertThat(loads).isEqualTo(2)
        }
}
