package com.mohammeduzair.easypick.feature.routes

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class VoiceCommandTest {
    private fun assertParsed(
        spoken: String,
        command: VoiceCommand,
    ) = assertThat(parseVoiceCommand(spoken)).isEqualTo(command)

    @Test
    fun `start serving with a number serves that route`() {
        assertParsed("start serving 140", VoiceCommand.Serve(140))
        assertParsed("Start Serving route 140", VoiceCommand.Serve(140))
        assertParsed("please START SERVING number 140 now", VoiceCommand.Serve(140))
    }

    @Test
    fun `digits said one by one make one number`() {
        assertParsed("start serving 1 4 0", VoiceCommand.Serve(140))
        assertParsed("start serving \u0661\u0664\u0660", VoiceCommand.Serve(140))
    }

    @Test
    fun `start serving without a usable number asks for one`() {
        assertParsed("start serving", VoiceCommand.ServeWithoutNumber)
        assertParsed("start serving route", VoiceCommand.ServeWithoutNumber)
        assertParsed("start serving 99999999999", VoiceCommand.ServeWithoutNumber)
        assertParsed("140 start serving", VoiceCommand.ServeWithoutNumber)
    }

    @Test
    fun `the Arabic phrase serves a route with either digit set`() {
        assertParsed("تجهيز المسار 140", VoiceCommand.Serve(140))
        assertParsed("تجهيز المسار \u0661\u0664\u0660", VoiceCommand.Serve(140))
        assertParsed("جهز المسار رقم \u0661 \u0664 \u0660", VoiceCommand.Serve(140))
        assertParsed("جهّز مسار 140", VoiceCommand.Serve(140))
        assertParsed("تجهيز المسار", VoiceCommand.ServeWithoutNumber)
    }

    @Test
    fun `everything else is search text`() {
        assertParsed("North Market", VoiceCommand.Search("North Market"))
        assertParsed("140", VoiceCommand.Search("140"))
        assertParsed("restart serving 140", VoiceCommand.Search("restart serving 140"))
        assertParsed("تجهيز المساران", VoiceCommand.Search("تجهيز المساران"))
        assertParsed("مخابز الميناء", VoiceCommand.Search("مخابز الميناء"))
    }
}
