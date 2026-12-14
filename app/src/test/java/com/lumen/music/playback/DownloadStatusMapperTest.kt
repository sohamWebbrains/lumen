package com.lumen.music.playback

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.offline.Download
import androidx.media3.exoplayer.offline.DownloadProgress
import androidx.media3.exoplayer.offline.DownloadRequest
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.AudioQuality
import com.lumen.music.domain.model.DownloadPhase
import com.lumen.music.domain.model.DownloadState
import com.lumen.music.domain.model.DownloadStatus
import com.lumen.music.domain.model.DownloadSummary
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.TrackKey
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(UnstableApi::class)
@RunWith(AndroidJUnit4::class)
class DownloadStatusMapperTest {
    private fun download(
        state: Int,
        percent: Float = 40f,
        stopReason: Int = Download.STOP_REASON_NONE,
        failure: Int = Download.FAILURE_REASON_NONE,
    ): Download {
        val progress =
            DownloadProgress().apply {
                percentDownloaded = percent
                bytesDownloaded = 400
            }
        val request = DownloadRequest.Builder("audius:a", Uri.parse("lumen://audius/track/a")).build()
        return Download(request, state, 0, 0, 1_000, stopReason, failure, progress)
    }

    @Test
    fun given_eachManagerState_when_mapped_then_matchesTheAppState() {
        assertThat(DownloadStatusMapper.map(download(Download.STATE_QUEUED))!!.state).isEqualTo(DownloadState.Queued)
        assertThat(DownloadStatusMapper.map(download(Download.STATE_DOWNLOADING)))
            .isEqualTo(DownloadStatus(DownloadState.Downloading, 0.4f, 400))
        assertThat(DownloadStatusMapper.map(download(Download.STATE_STOPPED, stopReason = 1))!!.state).isEqualTo(DownloadState.Paused)
        assertThat(DownloadStatusMapper.map(download(Download.STATE_COMPLETED))!!.progress).isEqualTo(1f)
        assertThat(DownloadStatusMapper.map(download(Download.STATE_FAILED, failure = Download.FAILURE_REASON_UNKNOWN))!!.state)
            .isEqualTo(DownloadState.Failed)
        assertThat(DownloadStatusMapper.map(download(Download.STATE_REMOVING))).isNull()
    }

    @Test
    fun given_unknownLength_when_mapped_then_progressIsZero() {
        assertThat(DownloadStatusMapper.map(download(Download.STATE_DOWNLOADING, percent = -1f))!!.progress).isEqualTo(0f)
    }

    private fun summary(
        vararg states: DownloadState,
        waiting: Boolean = false,
    ) = DownloadSummary.of(states.map { DownloadStatus(it, if (it == DownloadState.Completed) 1f else 0.5f) }, waiting)

    @Test
    fun given_collectionStates_when_summarised_then_phaseFollowsTheUnfinishedSongs() {
        assertThat(DownloadSummary.of(emptyList(), false).phase).isEqualTo(DownloadPhase.None)
        assertThat(summary(DownloadState.Completed, DownloadState.Completed).phase).isEqualTo(DownloadPhase.Complete)
        assertThat(summary(DownloadState.Completed, DownloadState.Queued).phase).isEqualTo(DownloadPhase.Downloading)
        assertThat(summary(DownloadState.Completed, DownloadState.Queued, waiting = true).phase).isEqualTo(DownloadPhase.Waiting)
        assertThat(summary(DownloadState.Paused, DownloadState.Completed).phase).isEqualTo(DownloadPhase.Paused)
        assertThat(summary(DownloadState.Failed, DownloadState.Completed).phase).isEqualTo(DownloadPhase.Failed)
        assertThat(summary(DownloadState.Completed, DownloadState.Downloading).percent).isEqualTo(75)
    }

    @Test
    fun given_lumenUris_when_parsed_then_qualityAndDownloadSurvive() {
        val key = TrackKey.of(SourceId.JAMENDO, "a b/c")
        val download = LumenUri.forDownload(key, AudioQuality.VeryHigh)
        val stream = LumenUri.withQuality(LumenUri.forTrack(key), AudioQuality.Low)

        assertThat(LumenUri.request(download)).isEqualTo(StreamRequest(key, AudioQuality.VeryHigh, download = true))
        assertThat(LumenUri.request(stream)).isEqualTo(StreamRequest(key, AudioQuality.Low))
        assertThat(LumenUri.cacheKey(download, null)).isEqualTo(key.value)
        assertThat(LumenUri.cacheKey(stream, null)).isEqualTo("${key.value}@Low")
        assertThat(LumenUri.cacheKey(LumenUri.forTrack(key), null)).isEqualTo(key.value)
    }
}
