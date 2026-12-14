package com.lumen.music.playback

import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheKeyFactory
import androidx.media3.datasource.okhttp.OkHttpDataSource
import com.lumen.music.domain.model.AudioQuality
import kotlinx.coroutines.runBlocking
import okhttp3.Call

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

    fun offlineFirst(
        downloads: DownloadCache,
        streaming: DataSource.Factory,
        quality: () -> AudioQuality,
    ): DataSource.Factory {
        val downloaded = readOnly(downloads.cache)
        return DataSource.Factory {
            OfflineFirstDataSource(downloaded.createDataSource(), streaming.createDataSource(), downloads::isComplete, quality)
        }
    }

    fun downloading(
        downloads: DownloadCache,
        callFactory: Call.Factory,
        userAgent: String,
        resolver: StreamResolver,
    ): CacheDataSource.Factory {
        val remote = ChunkedDataSource.Factory(network(callFactory, userAgent))
        return CacheDataSource
            .Factory()
            .setCache(downloads.cache)
            .setCacheKeyFactory(cacheKeyFactory)
            .setUpstreamDataSourceFactory { RefreshingDataSource(remote.createDataSource(), resolver, downloads::contentLength) }
    }

    private fun readOnly(cache: Cache): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(cache)
            .setCacheKeyFactory(cacheKeyFactory)
            .setCacheWriteDataSinkFactory(null)

    private fun resolve(
        spec: DataSpec,
        resolver: StreamResolver,
    ): DataSpec {
        val request = LumenUri.request(spec.uri.toString()) ?: return spec
        val url = runBlocking { resolver.resolve(request, forceRefresh = false) }
        return spec
            .buildUpon()
            .setUri(url)
            .setKey(request.key.value)
            .build()
    }
}
