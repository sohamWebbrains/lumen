package com.lumen.music.testutil

import com.lumen.music.data.network.LumenJson
import com.lumen.music.data.network.RetryInterceptor
import com.lumen.music.data.source.audius.AudiusHostStore
import com.lumen.music.data.source.audius.CachedAudiusHosts
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.CopyOnWriteArrayList

object ApiFixtures {
    fun read(path: String): String =
        requireNotNull(javaClass.classLoader?.getResource("api/$path")) { "Missing fixture api/$path" }.readText()
}

fun jsonResponse(
    body: String,
    code: Int = 200,
): MockResponse =
    MockResponse()
        .setResponseCode(code)
        .addHeader("Content-Type", "application/json")
        .setBody(body)

class RoutingDispatcher(
    private val routes: Map<String, String>,
) : Dispatcher() {
    val requests: MutableList<RecordedRequest> = CopyOnWriteArrayList()
    val inline: MutableMap<String, MockResponse> = mutableMapOf()

    override fun dispatch(request: RecordedRequest): MockResponse {
        requests += request
        val path = request.requestUrl?.encodedPath.orEmpty()
        inline[path]?.let { return it }
        val fixture = routes[path] ?: return jsonResponse("""{"code":404,"error":"Not Found"}""", code = 404)
        return jsonResponse(ApiFixtures.read(fixture))
    }

    fun lastRequestTo(path: String): RecordedRequest = requests.last { it.requestUrl?.encodedPath == path }
}

fun testClient(): OkHttpClient.Builder = OkHttpClient.Builder().addInterceptor(RetryInterceptor(sleeper = {}))

fun <T> retrofitApi(
    baseUrl: String,
    client: OkHttpClient,
    type: Class<T>,
): T =
    Retrofit
        .Builder()
        .baseUrl(baseUrl)
        .client(client)
        .addConverterFactory(LumenJson.asConverterFactory("application/json".toMediaType()))
        .build()
        .create(type)

class InMemoryHostStore(
    var value: CachedAudiusHosts? = null,
) : AudiusHostStore {
    var writes = 0

    override suspend fun read(): CachedAudiusHosts? = value

    override suspend fun write(value: CachedAudiusHosts) {
        writes++
        this.value = value
    }
}
