package com.lumen.music.data.source.saavn

import com.google.common.truth.Truth.assertThat
import com.lumen.music.domain.model.AudioQuality
import org.junit.Test

class SaavnStreamDecryptorTest {
    private val encrypted =
        "ID2ieOjCrwfgWvL5sXl4B1ImC5QfbsDy3oAkJDMbq8VkXOZU65DcFdrDhsTWIRT7u/8vMld9DHecVMFCBmD5/Rw7tS9a8Gtq"
    private val plain = "https://aac.saavncdn.com/248/46944eb7b4b31f5b0abf5eb2e1be2d2a_96.mp4"

    @Test
    fun given_knownPair_when_decrypt_then_returnsTheCdnUrl() {
        assertThat(SaavnStreamDecryptor.decrypt(encrypted)).isEqualTo(plain)
    }

    @Test
    fun given_escapedSlashes_when_decrypt_then_stillDecodes() {
        assertThat(SaavnStreamDecryptor.decrypt(encrypted.replace("/", "\\/"))).isEqualTo(plain)
    }

    @Test
    fun given_garbage_when_decrypt_then_returnsNull() {
        assertThat(SaavnStreamDecryptor.decrypt("not-base64!!")).isNull()
        assertThat(SaavnStreamDecryptor.decrypt("")).isNull()
    }

    @Test
    fun given_url_when_encryptThenDecrypt_then_roundTrips() {
        assertThat(SaavnStreamDecryptor.decrypt(SaavnStreamDecryptor.encrypt(plain))).isEqualTo(plain)
    }

    @Test
    fun given_qualities_when_streamUrl_then_swapsTheBitrateSuffix() {
        assertThat(SaavnStreamDecryptor.streamUrl(encrypted, AudioQuality.Low)).endsWith("_96.mp4")
        assertThat(SaavnStreamDecryptor.streamUrl(encrypted, AudioQuality.Normal)).endsWith("_160.mp4")
        assertThat(SaavnStreamDecryptor.streamUrl(encrypted, AudioQuality.High)).endsWith("_320.mp4")
        assertThat(SaavnStreamDecryptor.streamUrl(encrypted, AudioQuality.VeryHigh)).endsWith("_320.mp4")
    }

    @Test
    fun given_no320_when_highQuality_then_fallsBackTo160() {
        assertThat(SaavnStreamDecryptor.streamUrl(encrypted, AudioQuality.VeryHigh, has320 = false)).endsWith("_160.mp4")
    }
}
