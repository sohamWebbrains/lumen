package com.lumen.music.feature.player

import android.app.Application
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.asImageBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testTrack
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class TrackSharerTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val sharer = TrackSharer(app)
    private val track =
        testTrack(SourceId.AUDIUS, "apricot-1", title = "Apricot Receiver", artist = "Iona Veyl")
            .copy(shareUrl = "https://example.org/track/apricot")
            .shareContent(app::getString)
    private val card = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).asImageBitmap()

    @Test
    fun given_card_when_writeCard_then_singlePngInShareCache() {
        sharer.writeCard(card, track.copy(title = "Old"))
        val file = sharer.writeCard(card, track)

        assertThat(file.parentFile).isEqualTo(File(app.cacheDir, TrackSharer.SHARE_DIRECTORY))
        assertThat(file.name).isEqualTo("lumen-apricot1.png")
        assertThat(file.length()).isGreaterThan(0L)
        assertThat(file.parentFile!!.listFiles()!!.toList()).containsExactly(file)
    }

    @Test
    fun given_image_when_shareIntent_then_streamGrantAndTextAreSet() {
        val image = Uri.parse("content://${app.packageName}.share/share/lumen.png")

        val intent = sharer.shareIntent(track, image, "com.whatsapp")

        assertThat(intent.action).isEqualTo(Intent.ACTION_SEND)
        assertThat(intent.type).isEqualTo("image/png")
        assertThat(intent.`package`).isEqualTo("com.whatsapp")
        assertThat(intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION).isNotEqualTo(0)
        assertThat(intent.clipData!!.getItemAt(0).uri).isEqualTo(image)
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).contains("Apricot Receiver")
        assertThat(intent.getStringExtra(Intent.EXTRA_TEXT)).contains("https://example.org/track/apricot")
    }

    @Test
    fun given_noImage_when_shareIntent_then_plainText() {
        val intent = sharer.shareIntent(track, null, null)

        assertThat(intent.type).isEqualTo("text/plain")
        assertThat(intent.clipData).isNull()
        assertThat(intent.`package`).isNull()
    }

    @Test
    fun given_link_when_copyLink_then_clipboardHoldsUrl() {
        val result = sharer.share(ShareTarget.CopyLink, track, null)

        val clip = app.getSystemService(ClipboardManager::class.java).primaryClip!!
        assertThat(result).isEqualTo(ShareResult.LinkCopied)
        assertThat(clip.getItemAt(0).text.toString()).isEqualTo("https://example.org/track/apricot")
    }

    @Test
    fun given_noLink_when_copyLink_then_reportsNoLink() {
        assertThat(sharer.share(ShareTarget.CopyLink, track.copy(link = null), null)).isEqualTo(ShareResult.NoLink)
    }

    @Test
    fun given_more_when_share_then_launchesChooserWithCardFromOwnProvider() {
        val result = sharer.share(ShareTarget.More, track, card)

        assertThat(result).isEqualTo(ShareResult.Done)
        val started = shadowOf(app).nextStartedActivity
        val inner = started.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertThat(started.action).isEqualTo(Intent.ACTION_CHOOSER)
        assertThat(started.flags and Intent.FLAG_ACTIVITY_NEW_TASK).isNotEqualTo(0)
        val stream = inner.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)!!
        assertThat(inner.type).isEqualTo("image/png")
        assertThat(stream.scheme).isEqualTo("content")
        assertThat(stream.authority).isEqualTo("${app.packageName}.share")
    }

    @Test
    fun given_appsNotInstalled_when_available_then_onlyBuiltInTargets() {
        assertThat(sharer.available(track)).containsExactly(ShareTarget.CopyLink, ShareTarget.SaveImage, ShareTarget.More).inOrder()
    }
}
