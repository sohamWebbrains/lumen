package com.lumen.music.data.repository

import android.content.Context
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.size.Precision

fun interface ArtworkPrefetcher {
    fun prefetch(urls: List<String>)
}

class CoilArtworkPrefetcher(
    private val context: Context,
) : ArtworkPrefetcher {
    override fun prefetch(urls: List<String>) {
        val loader = SingletonImageLoader.get(context)
        urls.forEach { url ->
            loader.enqueue(
                ImageRequest
                    .Builder(context)
                    .data(url)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .size(DECODE_PX)
                    .precision(Precision.INEXACT)
                    .build(),
            )
        }
    }

    private companion object {
        const val DECODE_PX = 64
    }
}
