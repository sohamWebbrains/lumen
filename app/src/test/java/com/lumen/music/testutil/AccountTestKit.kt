@file:Suppress("MatchingDeclarationName")

package com.lumen.music.testutil

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.lumen.music.data.account.CredentialsStore
import com.lumen.music.data.account.SecretCipher

class ReversingCipher : SecretCipher {
    override fun encrypt(
        plain: ByteArray,
        context: ByteArray,
    ): ByteArray = plain.reversedArray()

    override fun decrypt(
        sealed: ByteArray,
        context: ByteArray,
    ): ByteArray = sealed.reversedArray()
}

fun testCredentials(name: String = "test_credentials"): CredentialsStore {
    val prefs = ApplicationProvider.getApplicationContext<Context>().getSharedPreferences(name, Context.MODE_PRIVATE)
    prefs.edit().clear().commit()
    return CredentialsStore(prefs, ReversingCipher())
}
