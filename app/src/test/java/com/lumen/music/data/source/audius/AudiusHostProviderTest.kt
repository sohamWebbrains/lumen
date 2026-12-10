package com.lumen.music.data.source.audius

import com.google.common.truth.Truth.assertThat
import com.lumen.music.testutil.InMemoryHostStore
import com.lumen.music.testutil.MutableClock
import com.lumen.music.testutil.jsonResponse
import com.lumen.music.testutil.retrofitApi
import com.lumen.music.testutil.testClient
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Test
import java.io.IOException
import java.time.Duration

class AudiusHostProviderTest {
    private val clock = MutableClock()
    private val servers = mutableListOf<MockWebServer>()

    @After
    fun tearDown() {
        servers.forEach { it.shutdown() }
    }

    private fun server(): MockWebServer = MockWebServer().also { servers += it }

    @Test
    fun given_noCache_when_currentHost_then_discoversAndPersistsFirstHost() =
        runTest {
            val store = InMemoryHostStore()
            val provider = AudiusHostProvider({ listOf("https://a.example", "https://b.example") }, store, clock)

            assertThat(provider.currentHost()).isEqualTo("https://a.example")
            assertThat(store.value?.hosts).containsExactly("https://a.example", "https://b.example").inOrder()
            assertThat(store.value?.fetchedAtMs).isEqualTo(clock.millis())
        }

    @Test
    fun given_freshCache_when_currentHost_then_skipsDiscovery() =
        runTest {
            var discoveries = 0
            val store = InMemoryHostStore(CachedAudiusHosts(listOf("https://cached.example"), "https://cached.example", clock.millis()))
            val provider =
                AudiusHostProvider({
                    discoveries++
                    listOf("https://new.example")
                }, store, clock)

            assertThat(provider.currentHost()).isEqualTo("https://cached.example")
            assertThat(discoveries).isEqualTo(0)
        }

    @Test
    fun given_cacheOlderThan24h_when_currentHost_then_rediscovers() =
        runTest {
            val stale = clock.millis() - Duration.ofHours(25).toMillis()
            val store = InMemoryHostStore(CachedAudiusHosts(listOf("https://old.example"), "https://old.example", stale))
            val provider = AudiusHostProvider({ listOf("https://new.example") }, store, clock)

            assertThat(provider.currentHost()).isEqualTo("https://new.example")
        }

    @Test
    fun given_discoveryFails_when_currentHost_then_usesStaleCacheOrFallback() =
        runTest {
            val stale = clock.millis() - Duration.ofHours(30).toMillis()
            val withStale =
                AudiusHostProvider(
                    { throw IOException("offline") },
                    InMemoryHostStore(CachedAudiusHosts(listOf("https://old.example"), "https://old.example", stale)),
                    clock,
                )
            val empty = AudiusHostProvider({ throw IOException("offline") }, InMemoryHostStore(), clock)

            assertThat(withStale.currentHost()).isEqualTo("https://old.example")
            assertThat(empty.currentHost()).isEqualTo(AudiusHostProvider.DEFAULT_HOST)
        }

    @Test
    fun given_hostFails_when_markFailed_then_switchesToNextAndPersists() =
        runTest {
            val store = InMemoryHostStore()
            val provider = AudiusHostProvider({ listOf("https://a.example", "https://b.example") }, store, clock)
            provider.currentHost()

            val next = provider.markFailed("https://a.example")

            assertThat(next).isEqualTo("https://b.example")
            assertThat(provider.currentHost()).isEqualTo("https://b.example")
            assertThat(store.value?.selected).isEqualTo("https://b.example")
            assertThat(provider.markFailed("https://b.example")).isNull()
        }

    @Test
    fun given_firstHostReturns503_when_requesting_then_interceptorFailsOverToSecondHost() =
        runTest {
            val bad = server().apply { enqueue(jsonResponse("{}", code = 503)) }
            val good = server().apply { enqueue(jsonResponse("""{"data":[{"id":"t1","title":"From B"}]}""")) }
            bad.start()
            good.start()
            val hosts = listOf(bad.url("/").toString().trimEnd('/'), good.url("/").toString().trimEnd('/'))
            val store = InMemoryHostStore()
            val provider = AudiusHostProvider({ hosts }, store, clock)
            val api = audiusApi(OkHttpClient.Builder(), provider)

            val result = api.trending(limit = 1).data.orEmpty()

            assertThat(result.single().title).isEqualTo("From B")
            assertThat(bad.requestCount).isEqualTo(1)
            assertThat(good.requestCount).isEqualTo(1)
            assertThat(store.value?.selected).isEqualTo(hosts[1])
        }

    @Test
    fun given_firstHostDropsConnection_when_requesting_then_interceptorFailsOver() =
        runTest {
            val bad = server().apply { enqueue(okhttp3.mockwebserver.MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START)) }
            val good = server().apply { enqueue(jsonResponse("""{"data":[{"id":"t2","title":"Recovered"}]}""")) }
            bad.start()
            good.start()
            val hosts = listOf(bad.url("/").toString().trimEnd('/'), good.url("/").toString().trimEnd('/'))
            val provider = AudiusHostProvider({ hosts }, InMemoryHostStore(), clock)
            val api = audiusApi(OkHttpClient.Builder(), provider)

            assertThat(
                api
                    .trending(limit = 1)
                    .data
                    .orEmpty()
                    .single()
                    .title,
            ).isEqualTo("Recovered")
        }

    @Test
    fun given_discoveryEndpoint_when_fetchingHosts_then_parsesDataArray() =
        runTest {
            val discoveryServer =
                server().apply {
                    enqueue(
                        jsonResponse(
                            com.lumen.music.testutil.ApiFixtures
                                .read("audius/host_discovery.json"),
                        ),
                    )
                }
            discoveryServer.start()

            val hosts = HttpAudiusDiscovery(testClient().build(), discoveryServer.url("/").toString()).hosts()

            assertThat(hosts).containsExactly("https://api.audius.co")
        }

    private fun audiusApi(
        builder: OkHttpClient.Builder,
        provider: AudiusHostProvider,
    ): AudiusApi =
        retrofitApi(
            AudiusApi.PLACEHOLDER_BASE_URL,
            builder
                .addInterceptor(AudiusAppNameInterceptor("Lumen"))
                .addInterceptor(AudiusHostInterceptor(provider))
                .build(),
            AudiusApi::class.java,
        )
}
