package com.lumen.music.data.source.fixture

import com.lumen.music.data.source.MusicSource
import com.lumen.music.di.FixtureSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface FixtureSourceModule {
    @Binds
    @FixtureSource
    fun bindFixtureSource(source: FixtureMusicSource): MusicSource
}
