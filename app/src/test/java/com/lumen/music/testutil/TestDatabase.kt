package com.lumen.music.testutil

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.lumen.music.data.local.db.LumenDatabase

fun inMemoryDatabase(): LumenDatabase =
    Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), LumenDatabase::class.java)
        .allowMainThreadQueries()
        .build()
