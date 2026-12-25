package com.mohammeduzair.easypick.core.network.di

import javax.inject.Qualifier

/** The address of the API, ending in `/v1/`. The app provides it. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class BaseUrl
