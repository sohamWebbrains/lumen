package com.lumen.music.data.releases

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.google.common.truth.Truth.assertThat
import com.lumen.music.data.local.prefs.UserPreferences
import com.lumen.music.domain.model.SourceId
import com.lumen.music.domain.model.UpdateKind
import com.lumen.music.domain.model.UpdateTarget
import com.lumen.music.domain.model.UpdateTargetKind
import com.lumen.music.testutil.testPreferences
import com.lumen.music.testutil.testTrack
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class NewReleasesWorkerTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val harness = ReleasesHarness()
    private val preferences = testPreferences(UserPreferences())
    private val manager = app.getSystemService(NotificationManager::class.java)

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    }

    @After
    fun tearDown() {
        harness.close()
    }

    private fun run(attempt: Int = 0): ListenableWorker.Result =
        runBlocking {
            TestListenableWorkerBuilder<NewReleasesWorker>(app)
                .setRunAttemptCount(attempt)
                .setWorkerFactory(
                    object : WorkerFactory() {
                        override fun createWorker(
                            appContext: Context,
                            workerClassName: String,
                            workerParameters: WorkerParameters,
                        ): ListenableWorker =
                            NewReleasesWorker(appContext, workerParameters, harness.checker, preferences, UpdateNotifier(appContext))
                    },
                ).build()
                .doWork()
        }

    private fun titles() = runBlocking { harness.current().map { it.title } }

    private fun posted(): List<Notification> = shadowOf(manager).allNotifications

    @Test
    fun given_followedArtist_when_workerRuns_then_recentReleaseAppearsInWhatsNew() =
        runBlocking {
            harness.jamendo.albums = listOf(harness.album("back", "2020-02-02"), harness.album("new", "2026-12-12"))
            harness.follow(ReleasesHarness.IONA)

            val result = run()

            val update = harness.current().single()
            assertThat(result).isEqualTo(ListenableWorker.Result.success())
            assertThat(update.title).isEqualTo("Album new")
            assertThat(update.person).isEqualTo(ReleasesHarness.IONA)
            assertThat(update.kind).isEqualTo(UpdateKind.Album)
            assertThat(update.target).isEqualTo(UpdateTarget(UpdateTargetKind.Album, "jamendo:new"))
            assertThat(update.read).isFalse()
        }

    @Test
    fun given_knownReleases_when_workerRunsAgain_then_insertsOnlyNewItems() {
        harness.jamendo.albums = listOf(harness.album("one", "2026-12-01"))
        runBlocking { harness.follow(ReleasesHarness.IONA) }
        run()
        run()
        assertThat(titles()).containsExactly("Album one")

        harness.jamendo.albums += harness.album("two", "2026-12-14")
        harness.jamendo.singles = listOf(testTrack(SourceId.JAMENDO, "s1", "Loose Single"))
        run()
        run()

        assertThat(titles()).containsExactly("Album one", "Album two", "Loose Single")
    }

    @Test
    fun given_oneCallFails_when_workerRuns_then_artistIsRetriedLaterWithoutFalseAlerts() {
        harness.jamendo.albums = listOf(harness.album("one", "2026-12-01"))
        harness.jamendo.failingCalls = setOf("artistSingles")
        runBlocking { harness.follow(ReleasesHarness.IONA) }

        assertThat(run()).isEqualTo(ListenableWorker.Result.retry())
        assertThat(run(attempt = NewReleasesWorker.MAX_RETRIES)).isEqualTo(ListenableWorker.Result.success())
        assertThat(titles()).isEmpty()

        harness.jamendo.failingCalls = emptySet()
        run()
        assertThat(titles()).containsExactly("Album one")
    }

    @Test
    fun given_oneArtistDown_when_workerRuns_then_othersStillChecked() {
        harness.jamendo.albums = listOf(harness.album("one", "2026-12-01"))
        harness.audius.failingCalls = setOf("artist")
        runBlocking {
            harness.follow(ReleasesHarness.IONA)
            harness.follow("Maro Venn", SourceId.AUDIUS)
        }

        assertThat(run()).isEqualTo(ListenableWorker.Result.success())
        assertThat(titles()).containsExactly("Album one")
    }

    @Test
    fun given_savedPlaylist_when_tracksAreAdded_then_reportsHowMany() =
        runBlocking {
            harness.savePlaylist("mix")
            harness.jamendo.playlists = listOf(harness.playlist("mix", 5))
            run()
            assertThat(harness.current()).isEmpty()

            harness.jamendo.playlists = listOf(harness.playlist("mix", 8))
            run()
            harness.jamendo.playlists = listOf(harness.playlist("mix", 6))
            run()

            val update = harness.current().single()
            assertThat(update.kind).isEqualTo(UpdateKind.Playlist)
            assertThat(update.trackCount).isEqualTo(3)
            assertThat(update.description(app.resources)).isEqualTo("3 tracks added by Orris Fern.")
        }

    @Test
    fun given_unfollowedArtist_when_workerRuns_then_watchIsForgotten() =
        runBlocking {
            harness.jamendo.albums = listOf(harness.album("one", "2026-01-05"))
            harness.follow(ReleasesHarness.IONA)
            run()
            assertThat(harness.db.releaseDao().owners()).hasSize(1)

            harness.db.followDao().unfollow("jamendo:artist-${ReleasesHarness.IONA}")
            run()

            assertThat(harness.db.releaseDao().owners()).isEmpty()
            assertThat(harness.db.releaseDao().knownItems("artist/jamendo:artist-${ReleasesHarness.IONA}")).isEmpty()
        }

    @Test
    fun given_offline_when_workerRuns_then_retriesAndCallsNothing() {
        harness.connectivity.isOnline.value = false
        runBlocking { harness.follow(ReleasesHarness.IONA) }

        assertThat(run()).isEqualTo(ListenableWorker.Result.retry())
        assertThat(harness.jamendo.calls).isEmpty()
    }

    @Test
    fun given_oneNewRelease_when_workerRuns_then_postsANotificationThatNamesIt() {
        harness.jamendo.albums = listOf(harness.album("one", "2026-12-01"))
        runBlocking { harness.follow(ReleasesHarness.IONA) }

        run()

        val extras = posted().single().extras
        assertThat(extras.getString(Notification.EXTRA_TITLE)).isEqualTo("Album one")
        assertThat(extras.getString(Notification.EXTRA_TEXT)).isEqualTo("Iona Veyl released a new album.")
    }

    @Test
    fun given_severalNewReleases_when_workerRuns_then_postsOneSummary() {
        harness.jamendo.albums = listOf(harness.album("one", "2026-12-01"), harness.album("m", "2026-12-02", "Maro Venn"))
        runBlocking {
            harness.follow(ReleasesHarness.IONA)
            harness.follow("Maro Venn")
        }

        run()

        assertThat(posted().single().extras.getString(Notification.EXTRA_TITLE)).isEqualTo("2 new updates")
    }

    @Test
    fun given_notificationsTurnedOffOrDenied_when_workerRuns_then_onlyWhatsNewChanges() {
        harness.jamendo.albums = listOf(harness.album("one", "2026-12-01"))
        runBlocking {
            harness.follow(ReleasesHarness.IONA)
            preferences.update { it.copy(notifyNewReleases = false) }
        }
        run()
        assertThat(titles()).hasSize(1)
        assertThat(posted()).isEmpty()

        runBlocking { preferences.update { it.copy(notifyNewReleases = true) } }
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        harness.jamendo.albums += harness.album("two", "2026-12-13")
        run()
        assertThat(titles()).hasSize(2)
        assertThat(posted()).isEmpty()
    }

    @Test
    fun given_scheduledTwice_when_listed_then_onePeriodicJobNeedingNetwork() {
        WorkManagerTestInitHelper.initializeTestWorkManager(app, Configuration.Builder().build())

        NewReleasesWorker.schedule(app)
        NewReleasesWorker.schedule(app)

        val info =
            WorkManager
                .getInstance(app)
                .getWorkInfosForUniqueWork(NewReleasesWorker.NAME)
                .get()
                .single()
        assertThat(info.periodicityInfo?.repeatIntervalMillis).isEqualTo(TimeUnit.HOURS.toMillis(12))
        assertThat(info.constraints.requiredNetworkType).isEqualTo(NetworkType.CONNECTED)
    }
}
