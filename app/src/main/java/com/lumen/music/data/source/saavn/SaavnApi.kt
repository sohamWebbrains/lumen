package com.lumen.music.data.source.saavn

import kotlinx.serialization.json.JsonElement
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.QueryMap

interface SaavnApi {
    @GET("api.php")
    suspend fun call(
        @Query("__call") method: String,
        @QueryMap params: Map<String, String> = emptyMap(),
    ): Response<JsonElement>

    companion object {
        const val BASE_URL = "https://www.jiosaavn.com/"
        const val CTX = "ctx"
        const val CTX_WEB = "web6dot0"
        const val CTX_ANDROID = "android"
    }
}
