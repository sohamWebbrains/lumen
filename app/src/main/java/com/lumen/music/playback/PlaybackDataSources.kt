package com.lumen.music.playback

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import kotlinx.coroutines.runBlocking
import okhttp3.Call
import java.io.File

@OptIn(UnstableApi::class)
object PlaybackDataSources {
    val cacheKeyFactory: CacheKeyFactory = CacheKeyFactory { spec -> LumenUri.cacheKey(spec.uri.toString(), spec.key) }

    fun resolving(
        upstream: DataSource.Factory,
        resolver: StreamResolver,
    ): DataSource.Factory = ResolvingDataSource.Factory(upstream) { spec -> resolve(spec, resolver) }

    fun cached(
        cache: Cache,
        upstream: DataSource.Factory,
    ): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(cache)
            .setUpstreamDataSourceFactory(upstream)
            .setCacheKeyFactory(cacheKeyFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

    fun network(
        callFactory: Call.Factory,
        userAgent: String,
    ): DataSource.Factory = OkHttpDataSource.Factory(callFactory).setUserAgent(userAgent)

    fun chain(
        cache: Cache,
        callFactory: Call.Factory,
        userAgent: String,
        resolver: StreamResolver,
    ): DataSource.Factory = cached(cache, resolving(ChunkedDataSource.Factory(network(callFactory, userAgent)), resolver))

    private fun resolve(
        spec: DataSpec,
        resolver: StreamResolver,
    ): DataSpec {
        val key = LumenUri.parse(spec.uri.toString()) ?: return spec
        val url = runBlocking { resolver.resolve(key, forceRefresh = false) }
        return spec
            .buildUpon()
            .setUri(url)
            .setKey(key.value)
            .build()
    }
}

@OptIn(UnstableApi::class)
class PlaybackCache(
    private val context: Context,
    private val maxBytes: () -> Long,
) {
    val cache: Cache by lazy {
        SimpleCache(File(context.cacheDir, DIRECTORY), LeastRecentlyUsedCacheEvictor(maxBytes()), StandaloneDatabaseProvider(context))
    }

    companion object {
        const val DIRECTORY = "media"
        const val BYTES_PER_MB = 1024L * 1024L
    }
}
