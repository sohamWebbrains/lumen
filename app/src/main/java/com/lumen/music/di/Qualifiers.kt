package com.lumen.music.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class FixtureSource

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BaseHttpClient

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class UserPrefsStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class NetworkPrefsStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
