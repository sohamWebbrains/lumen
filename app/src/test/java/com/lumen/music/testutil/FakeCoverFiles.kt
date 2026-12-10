package com.lumen.music.testutil

import android.net.Uri
import com.lumen.music.data.local.CoverFiles

class FakeCoverFiles(
    var failImport: Boolean = false,
) : CoverFiles {
    val imported = mutableListOf<String>()
    val deleted = mutableListOf<String>()
    private var next = 0

    override suspend fun import(source: Uri): String? {
        if (failImport) return null
        val path = "file:///covers/cover-${next++}.img"
        imported += path
        return path
    }

    override suspend fun delete(uri: String) {
        deleted += uri
    }
}
