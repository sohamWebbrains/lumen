package com.lumen.music.feature.player

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.playback.QueueEntry
import com.lumen.music.testutil.testTrack
import org.junit.Test

class QueueDraftTest {
    private val upcoming =
        listOf(
            QueueEntry(1, testTrack(SourceId.AUDIUS, "q1"), queued = true),
            QueueEntry(2, testTrack(SourceId.AUDIUS, "q2"), queued = true),
            QueueEntry(3, testTrack(SourceId.JAMENDO, "c1"), queued = false),
            QueueEntry(4, testTrack(SourceId.JAMENDO, "c2"), queued = false),
            QueueEntry(5, testTrack(SourceId.JAMENDO, "c3"), queued = false),
        )

    @Test
    fun given_upcoming_when_splitting_then_leadingQueuedRunIsItsOwnSection() {
        val sections = QueueSections.of(upcoming)

        assertThat(sections.queued.map { it.index }).containsExactly(1, 2).inOrder()
        assertThat(sections.context.map { it.index }).containsExactly(3, 4, 5).inOrder()
    }

    @Test
    fun given_drag_when_movingWithinSection_then_draftReordersAndCommitMapsToPlayer() {
        val draft = QueueDraft(QueueSections.of(upcoming))
        val keys = draft.upcomingKeys

        assertThat(draft.move(keys[2], keys[1])).isTrue()
        assertThat(draft.move(keys[2], keys[0])).isTrue()

        assertThat(draft.upcoming.map { it.index }).containsExactly(5, 3, 4).inOrder()
        assertThat(draft.commit(upcoming[4])).isEqualTo(5 to 3)
    }

    @Test
    fun given_drag_when_crossingSections_then_ignored() {
        val draft = QueueDraft(QueueSections.of(upcoming))

        assertThat(draft.move(draft.queuedKeys[0], draft.upcomingKeys[0])).isFalse()
        assertThat(draft.move(null, draft.upcomingKeys[0])).isFalse()
        assertThat(draft.queued.map { it.index }).containsExactly(1, 2).inOrder()
    }

    @Test
    fun given_untouchedDraft_when_commit_then_nothingToMove() {
        val draft = QueueDraft(QueueSections.of(upcoming))

        assertThat(draft.commit(upcoming[0])).isNull()
    }

    @Test
    fun given_accessibilityShift_when_movingUpOrDown_then_clampedToSection() {
        val draft = QueueDraft(QueueSections.of(upcoming))

        assertThat(draft.shift(upcoming[2], 1)).isEqualTo(3 to 4)
        assertThat(draft.shift(upcoming[2], -1)).isNull()
        assertThat(draft.shift(upcoming[1], -1)).isEqualTo(2 to 1)
    }

    @Test
    fun given_duplicateTracks_when_building_keys_then_keysStayUnique() {
        val track = testTrack(SourceId.AUDIUS, "same")
        val keys = QueueDraft.keysOf(listOf(QueueEntry(1, track, false), QueueEntry(2, track, false)), QueueDraft.CONTEXT_PREFIX)

        assertThat(keys).containsNoDuplicates()
    }
}
