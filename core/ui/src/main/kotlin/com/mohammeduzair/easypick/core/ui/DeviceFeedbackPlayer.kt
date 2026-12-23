package com.mohammeduzair.easypick.core.ui

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.VibrationEffect
import android.os.Vibrator
import com.mohammeduzair.easypick.core.domain.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import javax.inject.Inject

private const val TONE_MILLIS = 100
private const val TONE_VOLUME = 80
private const val TAP_MILLIS = 40L
private val DOUBLE_TAP_TIMINGS = longArrayOf(0, 60, 80, 60)
private const val NO_REPEAT = -1

internal class DeviceFeedbackPlayer
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val settings: SettingsRepository,
    ) : FeedbackPlayer {
        // A device with no free audio track throws here; feedback then stays silent.
        private val tones by lazy {
            runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME) }.getOrNull()
        }

        override suspend fun positive() =
            play(
                tone = ToneGenerator.TONE_PROP_ACK,
                vibration = VibrationEffect.createOneShot(TAP_MILLIS, VibrationEffect.DEFAULT_AMPLITUDE),
            )

        override suspend fun negative() =
            play(
                tone = ToneGenerator.TONE_SUP_ERROR,
                vibration = VibrationEffect.createWaveform(DOUBLE_TAP_TIMINGS, NO_REPEAT),
            )

        private suspend fun play(
            tone: Int,
            vibration: VibrationEffect,
        ) {
            context.getSystemService(Vibrator::class.java).vibrate(vibration)
            if (settings.settings.first().soundsEnabled) tones?.startTone(tone, TONE_MILLIS)
        }
    }
