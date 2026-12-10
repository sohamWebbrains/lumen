package com.lumen.music.domain.text

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TextTest {
    @Test
    fun given_variants_when_normalize_then_collapsesCaseAccentsPunctuationAndFeatures() {
        assertThat(TextNormalizer.normalize("  Café  Déjà-Vu! ")).isEqualTo("cafe deja vu")
        assertThat(TextNormalizer.normalize("Midnight (Radio Edit)")).isEqualTo("midnight")
        assertThat(TextNormalizer.normalize("Glow feat. Someone")).isEqualTo("glow")
        assertThat(TextNormalizer.dedupKey("Glow [Remastered]", "MARO  Venn")).isEqualTo(TextNormalizer.dedupKey("glow", "maro venn"))
    }

    @Test
    fun given_lrcText_when_parseSynced_then_readsTimestampsInOrder() {
        val lyrics =
            LrcParser.parseSynced(
                listOf("[00:12.50]b", "[00:01.2]a", "[01:02.345]c", "no tag", "[00:03][00:04.00]twice").joinToString("\n"),
            )!!

        assertThat(lyrics.synced).isTrue()
        assertThat(lyrics.lines.map { it.timeMs }).containsExactly(1_200L, 3_000L, 4_000L, 12_500L, 62_345L).inOrder()
        assertThat(lyrics.lines.map { it.text }).containsExactly("a", "twice", "twice", "b", "c").inOrder()
    }

    @Test
    fun given_plainOrEmptyText_when_parsing_then_trimsOrReturnsNull() {
        val plain = LrcParser.parsePlain(listOf("", " first ", "second", "", "").joinToString("\r\n"))!!

        assertThat(plain.synced).isFalse()
        assertThat(plain.lines.map { it.text }).containsExactly("first", "second").inOrder()
        assertThat(LrcParser.parseSynced("no tags here")).isNull()
        assertThat(LrcParser.parsePlain("   ")).isNull()
    }
}
