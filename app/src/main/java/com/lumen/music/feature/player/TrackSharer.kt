package com.lumen.music.feature.player

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import com.lumen.music.R
import com.lumen.music.domain.model.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import javax.inject.Inject

enum class ShareTarget(
    val packageName: String?,
) {
    CopyLink(null),
    SaveImage(null),
    Instagram("com.instagram.android"),
    WhatsApp("com.whatsapp"),
    More(null),
}

data class ShareContent(
    val id: String,
    val title: String,
    val message: String,
    val link: String? = null,
    val offersLink: Boolean = true,
)

fun Track.shareContent(text: (Int) -> String): ShareContent =
    ShareContent(
        id = key.rawId,
        title = title,
        message = text(R.string.share_message).format(title, artist.name),
        link = shareUrl,
    )

interface ShareActions {
    fun available(content: ShareContent): List<ShareTarget>

    fun share(
        target: ShareTarget,
        content: ShareContent,
        card: ImageBitmap?,
    ): ShareResult

    companion object {
        val Inert: ShareActions =
            object : ShareActions {
                override fun available(content: ShareContent): List<ShareTarget> = ShareTarget.entries

                override fun share(
                    target: ShareTarget,
                    content: ShareContent,
                    card: ImageBitmap?,
                ): ShareResult = ShareResult.Done
            }
    }
}

enum class ShareResult {
    Done,
    LinkCopied,
    ImageSaved,
    NoLink,
    Failed,
}

class TrackSharer
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ShareActions {
        override fun available(content: ShareContent): List<ShareTarget> =
            ShareTarget.entries.filter { target ->
                when (target) {
                    ShareTarget.CopyLink -> content.offersLink
                    ShareTarget.SaveImage -> Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
                    ShareTarget.Instagram, ShareTarget.WhatsApp -> isInstalled(target.packageName!!)
                    else -> true
                }
            }

        override fun share(
            target: ShareTarget,
            content: ShareContent,
            card: ImageBitmap?,
        ): ShareResult =
            try {
                when (target) {
                    ShareTarget.CopyLink -> copyLink(content)
                    ShareTarget.SaveImage -> card?.let { saveToPictures(it, content) } ?: ShareResult.Failed
                    ShareTarget.Instagram, ShareTarget.WhatsApp, ShareTarget.More -> send(target, content, card)
                }
            } catch (error: ActivityNotFoundException) {
                failed(error)
            } catch (error: IOException) {
                failed(error)
            } catch (error: IllegalArgumentException) {
                failed(error)
            } catch (error: SecurityException) {
                failed(error)
            }

        private fun failed(error: Exception): ShareResult {
            Log.w(LOG_TAG, "Share failed", error)
            return ShareResult.Failed
        }

        fun writeCard(
            card: ImageBitmap,
            content: ShareContent,
        ): File {
            val directory = File(context.cacheDir, SHARE_DIRECTORY).apply { mkdirs() }
            directory.listFiles()?.forEach { it.delete() }
            val file = File(directory, "lumen-${content.id.filter { it.isLetterOrDigit() }.ifEmpty { "track" }}.png")
            file.outputStream().use { stream -> card.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, stream) }
            return file
        }

        fun uriFor(file: File): Uri = FileProvider.getUriForFile(context, "${context.packageName}.share", file)

        fun shareIntent(
            content: ShareContent,
            image: Uri?,
            packageName: String?,
        ): Intent {
            val text = shareText(content)
            return Intent(Intent.ACTION_SEND).apply {
                if (image != null) {
                    type = PNG
                    putExtra(Intent.EXTRA_STREAM, image)
                    clipData = ClipData.newRawUri(content.title, image)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } else {
                    type = TEXT
                }
                putExtra(Intent.EXTRA_TEXT, text)
                putExtra(Intent.EXTRA_TITLE, content.title)
                packageName?.let { setPackage(it) }
            }
        }

        private fun shareText(content: ShareContent): String = content.link?.let { "${content.message}\n$it" } ?: content.message

        private fun copyLink(content: ShareContent): ShareResult {
            val url = content.link ?: return ShareResult.NoLink
            context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText(content.title, url))
            return ShareResult.LinkCopied
        }

        private fun send(
            target: ShareTarget,
            content: ShareContent,
            card: ImageBitmap?,
        ): ShareResult {
            val uri = card?.let { uriFor(writeCard(it, content)) }
            val intent = shareIntent(content, uri, target.packageName)
            val launch =
                if (target == ShareTarget.More) {
                    Intent.createChooser(intent, context.getString(R.string.share_title))
                } else {
                    intent
                }
            context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return ShareResult.Done
        }

        private fun saveToPictures(
            card: ImageBitmap,
            content: ShareContent,
        ): ShareResult {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return ShareResult.Failed
            val values =
                ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, "Lumen - ${content.title}.png")
                    put(MediaStore.Images.Media.MIME_TYPE, PNG)
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Lumen")
                }
            val resolver = context.contentResolver
            val written =
                resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)?.let { uri ->
                    resolver.openOutputStream(uri)?.use { stream ->
                        card.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, stream)
                    }
                } ?: false
            return if (written) ShareResult.ImageSaved else ShareResult.Failed
        }

        @Suppress("SwallowedException")
        private fun isInstalled(packageName: String): Boolean =
            try {
                context.packageManager.getPackageInfo(packageName, 0)
                true
            } catch (error: android.content.pm.PackageManager.NameNotFoundException) {
                false
            }

        companion object {
            const val SHARE_DIRECTORY = "share"
            private const val PNG = "image/png"
            private const val TEXT = "text/plain"
            private const val PNG_QUALITY = 100
            private const val LOG_TAG = "TrackSharer"
        }
    }
