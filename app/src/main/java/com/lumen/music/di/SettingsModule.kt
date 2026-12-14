package com.lumen.music.di

import android.content.Context
import com.lumen.music.data.export.ContentDocumentWriter
import com.lumen.music.data.export.DocumentWriter
import com.lumen.music.data.export.LibraryExporter
import com.lumen.music.data.repository.LibraryRepository
import com.lumen.music.data.repository.SavedCollectionRepository
import com.lumen.music.feature.about.GeneratedLicenseCatalog
import com.lumen.music.feature.about.LicenseCatalog
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object SettingsModule {
    @Provides
    @Singleton
    fun provideDocumentWriter(
        @ApplicationContext context: Context,
    ): DocumentWriter = ContentDocumentWriter(context, Dispatchers.IO)

    @Provides
    @Singleton
    fun provideLibraryExporter(
        library: LibraryRepository,
        collections: SavedCollectionRepository,
        writer: DocumentWriter,
        clock: Clock,
    ): LibraryExporter = LibraryExporter(library, collections, writer, clock)

    @Provides
    @Singleton
    fun provideLicenseCatalog(
        @ApplicationContext context: Context,
    ): LicenseCatalog = GeneratedLicenseCatalog(context, Dispatchers.IO)
}
