package com.lumen.music.data.local

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

interface CoverFiles {
    suspend fun import(source: Uri): String?

    suspend fun delete(uri: String)
}

class PlaylistCoverStore(
    private val context: Context,
    private val io: CoroutineDispatcher,
) : CoverFiles {
    private val directory: File get() = File(context.filesDir, DIRECTORY).apply { mkdirs() }

    @Suppress("SwallowedException")
    override suspend fun import(source: Uri): String? =
        withContext(io) {
            val target = File(directory, "${UUID.randomUUID()}.img")
            try {
                val input = context.contentResolver.openInputStream(source) ?: return@withContext null
                input.use { stream -> target.outputStream().use { stream.copyTo(it) } }
                Uri.fromFile(target).toString()
            } catch (error: IOException) {
                target.delete()
                null
            } catch (error: SecurityException) {
                target.delete()
                null
            }
        }

    override suspend fun delete(uri: String) {
        withContext(io) {
            val path = uri.toUri().path ?: return@withContext
            val file = File(path)
            if (file.parentFile?.canonicalPath == directory.canonicalPath) file.delete()
        }
    }

    private companion object {
        const val DIRECTORY = "playlist_covers"
    }
}
