package com.lumen.music.playback

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.SourceId
import com.lumen.music.testutil.testTrack
import org.junit.Test

class QueueOrderTest {
    private fun entries(vararg indices: Int) = indices.map { QueueEntry(it, testTrack(SourceId.AUDIUS, "t$it"), queued = false) }

    @Test
    fun given_noQueuedItems_when_insertIndex_then_rightAfterCurrent() {
        assertThat(QueueOrder.queuedInsertIndex(0, listOf(false, false, false))).isEqualTo(1)
        assertThat(QueueOrder.queuedInsertIndex(2, listOf(false, false, false))).isEqualTo(3)
    }

    @Test
    fun given_queuedRun_when_insertIndex_then_afterTheRunBeforeContext() {
        assertThat(QueueOrder.queuedInsertIndex(0, listOf(false, true, true, false))).isEqualTo(3)
        assertThat(QueueOrder.queuedInsertIndex(1, listOf(false, false, true))).isEqualTo(3)
    }

    @Test
    fun given_sectionPositions_when_moveIndices_then_mapsToPlayerIndices() {
        val section = entries(4, 5, 6, 7)

        assertThat(QueueOrder.moveIndices(section, 0, 2)).isEqualTo(4 to 6)
        assertThat(QueueOrder.moveIndices(section, 3, 0)).isEqualTo(7 to 4)
    }

    @Test
    fun given_samePositionOrOutOfRange_when_moveIndices_then_null() {
        val section = entries(1, 2)

        assertThat(QueueOrder.moveIndices(section, 1, 1)).isNull()
        assertThat(QueueOrder.moveIndices(section, -1, 0)).isNull()
        assertThat(QueueOrder.moveIndices(section, 0, 5)).isNull()
    }
}
