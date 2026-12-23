package com.mohammeduzair.easypick.core.scanner

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.runTest
import org.junit.Test

private val inside = Box(0.3f, 0.4f, 0.7f, 0.6f)

private fun code(
    text: String,
    frame: Long,
    bounds: Box = inside,
) = ScannedCode(text, bounds, frame)

private fun resultOf(vararg codes: ScannedCode): String? =
    codes.fold(ScanProgress()) { progress, code -> progress.next(code, ScanFrame) }.result

class ScanMatchingTest {
    @Test
    fun `a code counts after two frames in a row`() {
        assertThat(resultOf(code("a", 1))).isNull()
        assertThat(resultOf(code("a", 1), code("a", 2))).isEqualTo("a")
    }

    @Test
    fun `a missed frame starts over`() {
        assertThat(resultOf(code("a", 1), code("a", 3))).isNull()
        assertThat(resultOf(code("a", 1), code("a", 3), code("a", 4))).isEqualTo("a")
    }

    @Test
    fun `the same code twice in one frame counts once`() {
        assertThat(resultOf(code("a", 1), code("a", 1))).isNull()
    }

    @Test
    fun `another code in between frames doesn't count for this one`() {
        assertThat(resultOf(code("a", 1), code("b", 2))).isNull()
        assertThat(resultOf(code("a", 1), code("b", 1), code("b", 2))).isEqualTo("b")
    }

    @Test
    fun `a code that sticks out of the frame doesn't count`() {
        val outside =
            listOf(
                inside.copy(left = 0.05f),
                inside.copy(top = 0.2f),
                inside.copy(right = 0.95f),
                inside.copy(bottom = 0.8f),
            )
        outside.forEach { bounds ->
            assertThat(resultOf(code("a", 1, bounds), code("a", 2, bounds))).isNull()
        }
    }

    @Test
    fun `the first result stays`() {
        assertThat(resultOf(code("a", 1), code("a", 2), code("b", 3), code("b", 4))).isEqualTo("a")
    }

    @Test
    fun `repeated frames give one result and end the reading`() =
        runTest {
            val read = mutableListOf<Long>()
            val codes = (1L..10L).map { code("a", it) }.asFlow().onEach { read += it.frame }

            assertThat(codes.firstConfirmed(ScanFrame)).isEqualTo("a")
            assertThat(read).containsExactly(1L, 2L).inOrder()
        }

    @Test
    fun `bounds are measured within the visible part of the upright image`() {
        // A 640 x 480 buffer of which x 80..560 is visible.
        val crop = Box(80f, 0f, 560f, 480f)
        assertThat(visibleBounds(Box(200f, 120f, 440f, 360f), crop, 640, 480, rotation = 0))
            .isEqualTo(Box(0.25f, 0.25f, 0.75f, 0.75f))
        // Turned by 90 or 270 degrees the image is 480 x 640 and y 80..560 is visible.
        listOf(90, 270).forEach { rotation ->
            assertThat(visibleBounds(Box(120f, 200f, 360f, 440f), crop, 640, 480, rotation))
                .isEqualTo(Box(0.25f, 0.25f, 0.75f, 0.75f))
        }
    }

    @Test
    fun `an off-centre visible part follows the rotation`() {
        // Visible: the left half of the buffer, which each turn moves elsewhere.
        val crop = Box(0f, 0f, 320f, 480f)
        val whole = Box(0f, 0f, 1f, 1f)
        assertThat(visibleBounds(Box(0f, 0f, 480f, 320f), crop, 640, 480, rotation = 90)).isEqualTo(whole)
        assertThat(visibleBounds(Box(320f, 0f, 640f, 480f), crop, 640, 480, rotation = 180)).isEqualTo(whole)
        assertThat(visibleBounds(Box(0f, 320f, 480f, 640f), crop, 640, 480, rotation = 270)).isEqualTo(whole)
    }
}
