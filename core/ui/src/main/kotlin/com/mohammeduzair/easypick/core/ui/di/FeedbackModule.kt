package com.mohammeduzair.easypick.core.ui.di

import com.mohammeduzair.easypick.core.ui.DeviceFeedbackPlayer
import com.mohammeduzair.easypick.core.ui.FeedbackPlayer
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface FeedbackModule {
    @Binds
    @Singleton
    fun feedbackPlayer(player: DeviceFeedbackPlayer): FeedbackPlayer
}
