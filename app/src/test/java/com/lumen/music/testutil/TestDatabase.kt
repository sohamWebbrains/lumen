package com.lumen.music.testutil

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.lumen.music.data.local.db.LumenDatabase
import kotlin.coroutines.CoroutineContext

fun inMemoryDatabase(): LumenDatabase =
    Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), LumenDatabase::class.java)
        .allowMainThreadQueries()
        .build()

fun inMemoryDatabase(queryContext: CoroutineContext): LumenDatabase =
    Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), LumenDatabase::class.java)
        .allowMainThreadQueries()
        .setQueryCoroutineContext(queryContext)
        .build()
