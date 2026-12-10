package com.lumen.music.data.source.jamendo

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class JamendoMapperTest {
    @Test
    fun given_ccUrls_when_license_then_buildsReadableNames() {
        assertThat(JamendoMapper.license("http://creativecommons.org/licenses/by/4.0/")?.name).isEqualTo("CC BY 4.0")
        assertThat(JamendoMapper.license("https://creativecommons.org/licenses/by-nc-nd/3.0/")?.name).isEqualTo("CC BY-NC-ND 3.0")
        assertThat(JamendoMapper.license("https://creativecommons.org/publicdomain/zero/1.0/")?.name).isEqualTo("CC0 1.0")
        assertThat(JamendoMapper.license("https://example.com/other")?.name).isEqualTo("Creative Commons")
        assertThat(JamendoMapper.license("")).isNull()
    }

    @Test
    fun given_imageWithoutWidth_when_artwork_then_usesSameUrlForAllSizes() {
        val art = JamendoMapper.artwork("https://img.example/cover.jpg")

        assertThat(art.small).isEqualTo("https://img.example/cover.jpg")
        assertThat(art.large).isEqualTo("https://img.example/cover.jpg")
        assertThat(JamendoMapper.artwork(" ").isEmpty).isTrue()
    }

    @Test
    fun given_emailOwner_when_displayOwner_then_hidesDomain() {
        assertThat(JamendoMapper.displayOwner("someone@example.com")).isEqualTo("someone")
        assertThat(JamendoMapper.displayOwner("dj")).isEqualTo("dj")
        assertThat(JamendoMapper.displayOwner("  ")).isNull()
    }
}
