package com.lumen.music.data.network

import com.google.common.truth.Truth.assertThat
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Test

class RateLimitInterceptorTest {
    private val server = MockWebServer().apply { start() }
    private var now = 0L
    private val sleeps = mutableListOf<Long>()
    private val interceptor =
        RateLimitInterceptor(
            permitsPerSecond = 5,
            burst = 3,
            now = { now },
            sleeper = { ms ->
                sleeps += ms
                now += ms
            },
        )
    private val client = OkHttpClient.Builder().addInterceptor(interceptor).build()

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun call(): Int =
        client
            .newCall(Request.Builder().url(server.url("/")).build())
            .execute()
            .use { it.code }

    @Test
    fun given_manyCalls_when_burstIsUsedUp_then_spacesRequestsTwoHundredMsApart() {
        repeat(6) { server.enqueue(MockResponse()) }

        repeat(6) { call() }

        assertThat(sleeps).containsExactly(200L, 200L, 200L).inOrder()
    }

    @Test
    fun given_429WithShortRetryAfter_when_calling_then_waitsAndRetriesOnce() {
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "2"))
        server.enqueue(MockResponse())

        assertThat(call()).isEqualTo(200)
        assertThat(sleeps).contains(2000L)
        assertThat(server.requestCount).isEqualTo(2)
    }

    @Test
    fun given_429WithLongRetryAfter_when_calling_then_returnsTheErrorWithoutWaiting() {
        server.enqueue(MockResponse().setResponseCode(429).setHeader("Retry-After", "60"))

        assertThat(call()).isEqualTo(429)
        assertThat(sleeps).isEmpty()
        assertThat(server.requestCount).isEqualTo(1)
    }

    @Test
    fun given_retryAfterHeader_when_parsed_then_returnsMillis() {
        assertThat(RateLimitInterceptor.retryAfterMs("3")).isEqualTo(3000L)
        assertThat(RateLimitInterceptor.retryAfterMs("Wed, 21 Oct 2026 07:28:00 GMT")).isNull()
        assertThat(RateLimitInterceptor.retryAfterMs(null)).isNull()
    }
}
