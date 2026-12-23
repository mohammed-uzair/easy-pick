package com.mohammeduzair.easypick.core.scanner

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CameraAccessTest {
    @Test
    fun `a device without camera says so whatever the permission`() {
        assertThat(access(hasCamera = false, isGranted = true)).isEqualTo(CameraAccess.NO_CAMERA)
    }

    @Test
    fun `a granted permission opens the camera even after a refusal`() {
        assertThat(access(isGranted = true, wasRefused = true)).isEqualTo(CameraAccess.GRANTED)
    }

    @Test
    fun `the first visit explains before asking`() {
        assertThat(access()).isEqualTo(CameraAccess.EXPLAIN)
    }

    @Test
    fun `a refusal that can be asked again asks again`() {
        assertThat(access(shouldShowRationale = true, wasRefused = true)).isEqualTo(CameraAccess.ASK)
    }

    @Test
    fun `a final refusal points to the settings`() {
        assertThat(access(wasRefused = true)).isEqualTo(CameraAccess.DENIED)
    }

    private fun access(
        hasCamera: Boolean = true,
        isGranted: Boolean = false,
        shouldShowRationale: Boolean = false,
        wasRefused: Boolean = false,
    ) = cameraAccess(hasCamera, isGranted, shouldShowRationale, wasRefused)
}
