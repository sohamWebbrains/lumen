package com.lumen.music.domain.text

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.LyricLine
import org.junit.Test

class LyricsParsingTest {
    private fun synced(vararg lines: String) = LrcParser.parseSynced(lines.joinToString("\n"))!!.lines

    @Test
    fun given_fractionPrecisions_when_parsing_then_convertsToMillis() {
        val lines = synced("[00:01.5]tenths", "[00:02.25]hundredths", "[00:03.125]millis", "[01:04]whole")

        assertThat(lines.map { it.timeMs }).containsExactly(1_500L, 2_250L, 3_125L, 64_000L).inOrder()
    }

    @Test
    fun given_repeatedTags_when_parsing_then_lineAppearsAtEachTime() {
        val lines = synced("[00:30.00][00:10.00]chorus", "[00:20.00]verse")

        assertThat(lines)
            .containsExactly(
                LyricLine(10_000L, "chorus"),
                LyricLine(20_000L, "verse"),
                LyricLine(30_000L, "chorus"),
            ).inOrder()
    }

    @Test
    fun given_offsetTag_when_parsing_then_shiftsEarlierAndClampsAtZero() {
        val lines = synced("[offset:+500]", "[00:00.20]start", "[00:05.00]later")

        assertThat(lines.map { it.timeMs }).containsExactly(0L, 4_500L).inOrder()
    }

    @Test
    fun given_negativeOffset_when_parsing_then_shiftsLater() {
        val lines = synced("[offset:-250]", "[00:01.00]line")

        assertThat(lines.single().timeMs).isEqualTo(1_250L)
    }

    @Test
    fun given_malformedLines_when_parsing_then_skipsThemAndKeepsInlineBrackets() {
        val lines = synced("[ar:Iona Veyl]", "[00:75.00]bad seconds", "not a tag", "[00:01.00]keep [this] text", "[00:02.00]")

        assertThat(lines).containsExactly(LyricLine(1_000L, "keep [this] text"), LyricLine(2_000L, "")).inOrder()
    }

    @Test
    fun given_onlyMetadata_when_parsing_then_null() {
        assertThat(LrcParser.parseSynced("[ti:Apricot Receiver]\n[offset:100]")).isNull()
    }

    @Test
    fun given_position_when_currentIndex_then_lastLineAtOrBeforePosition() {
        val lines = listOf(LyricLine(1_000, "a"), LyricLine(2_000, "b"), LyricLine(4_000, "c"))

        assertThat(LyricsTimeline.currentIndex(lines, 0)).isEqualTo(-1)
        assertThat(LyricsTimeline.currentIndex(lines, 1_000)).isEqualTo(0)
        assertThat(LyricsTimeline.currentIndex(lines, 3_999)).isEqualTo(1)
        assertThat(LyricsTimeline.currentIndex(lines, 60_000)).isEqualTo(2)
        assertThat(LyricsTimeline.currentIndex(emptyList(), 5_000)).isEqualTo(-1)
    }
}
