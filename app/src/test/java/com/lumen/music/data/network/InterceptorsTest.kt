package com.lumen.music.data.network

import com.google.common.truth.Truth.assertThat
import com.lumen.music.testutil.jsonResponse
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException

class InterceptorsTest {
    private val server = MockWebServer()
    private val sleeps = mutableListOf<Long>()

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun client() =
        OkHttpClient
            .Builder()
            .addInterceptor(
                RetryInterceptor(maxRetries = 2, baseDelayMs = 100, sleeper = {
                    sleeps +=
                        it
                }),
            ).build()

    @Test
    fun given_serverErrors_when_get_then_retriesWithExponentialBackoff() {
        server.enqueue(jsonResponse("{}", 500))
        server.enqueue(jsonResponse("{}", 503))
        server.enqueue(jsonResponse("""{"ok":true}"""))

        val response = client().newCall(Request.Builder().url(server.url("/x")).build()).execute()

        assertThat(response.code).isEqualTo(200)
        assertThat(server.requestCount).isEqualTo(3)
        assertThat(sleeps).containsExactly(100L, 200L).inOrder()
    }

    @Test
    fun given_persistentFailure_when_get_then_givesUpAfterTwoRetries() {
        repeat(4) { server.enqueue(jsonResponse("{}", 502)) }

        val response = client().newCall(Request.Builder().url(server.url("/x")).build()).execute()

        assertThat(response.code).isEqualTo(502)
        assertThat(server.requestCount).isEqualTo(3)
    }

    @Test
    fun given_ioError_when_get_then_retriesAndRethrowsAtTheEnd() {
        repeat(3) { server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)) }

        assertThrows(IOException::class.java) {
            client().newCall(Request.Builder().url(server.url("/x")).build()).execute()
        }
        assertThat(sleeps).hasSize(2)
    }

    @Test
    fun given_clientErrorOrPost_when_calling_then_doesNotRetry() {
        server.enqueue(jsonResponse("{}", 404))
        server.enqueue(jsonResponse("{}", 500))

        val notFound = client().newCall(Request.Builder().url(server.url("/x")).build()).execute()
        val post =
            client()
                .newCall(
                    Request
                        .Builder()
                        .url(server.url("/y"))
                        .post("{}".toRequestBody())
                        .build(),
                ).execute()

        assertThat(notFound.code).isEqualTo(404)
        assertThat(post.code).isEqualTo(500)
        assertThat(server.requestCount).isEqualTo(2)
    }

    @Test
    fun given_responseWithoutCacheHeaders_when_cacheControlApplied_then_addsMaxAge() {
        server.enqueue(jsonResponse("{}"))
        server.enqueue(jsonResponse("{}").addHeader("Cache-Control", "no-store"))
        val client = OkHttpClient.Builder().addNetworkInterceptor(CacheControlInterceptor(maxAgeSeconds = 60)).build()

        val first = client.newCall(Request.Builder().url(server.url("/a")).build()).execute()
        val second = client.newCall(Request.Builder().url(server.url("/b")).build()).execute()

        assertThat(first.header("Cache-Control")).isEqualTo("public, max-age=60")
        assertThat(second.header("Cache-Control")).isEqualTo("no-store")
    }
}
