package com.lumen.music.data.source.saavn

import android.annotation.SuppressLint
import com.lumen.music.domain.model.AudioQuality
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

@SuppressLint("GetInstance")
object SaavnStreamDecryptor {
    private const val KEY = "38346591"
    private const val TRANSFORMATION = "DES/ECB/PKCS5Padding"
    private val qualitySuffix = Regex("""_(96|160|320|48|12)\.(mp4|m4a|mp3)""")

    fun decrypt(encrypted: String): String? {
        val cleaned = encrypted.trim().replace("\\/", "/")
        if (cleaned.isEmpty()) return null
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(KEY.toByteArray(Charsets.US_ASCII), "DES"))
            String(cipher.doFinal(Base64.getDecoder().decode(cleaned)), Charsets.UTF_8).trim()
        }.getOrNull()?.takeIf { it.startsWith("http") }
    }

    fun encrypt(url: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(KEY.toByteArray(Charsets.US_ASCII), "DES"))
        return Base64.getEncoder().encodeToString(cipher.doFinal(url.toByteArray(Charsets.UTF_8)))
    }

    fun withQuality(
        url: String,
        quality: AudioQuality,
    ): String {
        val bitrate =
            when (quality) {
                AudioQuality.Low -> "96"
                AudioQuality.Normal -> "160"
                AudioQuality.High, AudioQuality.VeryHigh -> "320"
            }
        return qualitySuffix.replace(url) { match -> "_$bitrate.${match.groupValues[2]}" }
    }

    fun streamUrl(
        encrypted: String,
        quality: AudioQuality,
        has320: Boolean = true,
    ): String? {
        val base = decrypt(encrypted) ?: return null
        val effective = if (!has320 && quality >= AudioQuality.High) AudioQuality.Normal else quality
        return withQuality(base, effective)
    }
}
