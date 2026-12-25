package com.mohammeduzair.easypick.core.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.random.Random

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PictureEncodingTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun `a 4000 pixel picture becomes 2048 pixels`() {
        val picture = encodePicture(createBitmap(4000, 3000).bytes(Bitmap.CompressFormat.JPEG))

        assertThat(picture.mimeType).isEqualTo("image/jpeg")
        assertThat(size(picture.bytes)).isEqualTo(2048 to 1536)
    }

    @Test
    fun `a small picture keeps its size, a PNG stays PNG and WebP becomes JPEG`() {
        val png = encodePicture(createBitmap(30, 20).bytes(Bitmap.CompressFormat.PNG))
        val webp = encodePicture(createBitmap(30, 20).bytes(Bitmap.CompressFormat.WEBP_LOSSLESS))

        assertThat(png.mimeType).isEqualTo("image/png")
        assertThat(size(png.bytes)).isEqualTo(30 to 20)
        assertThat(webp.mimeType).isEqualTo("image/jpeg")
        assertThat(size(webp.bytes)).isEqualTo(30 to 20)
    }

    @Test
    fun `the orientation is applied and no metadata is left, also for a small picture`() {
        val file = folder.newFile("photo.jpg")
        file.writeBytes(createBitmap(30, 20).bytes(Bitmap.CompressFormat.JPEG))
        ExifInterface(file).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            setLatLong(52.52, 13.405)
            saveAttributes()
        }

        val picture = encodePicture(file.readBytes())

        val sent = exif(picture.bytes)
        assertThat(size(picture.bytes)).isEqualTo(20 to 30)
        assertThat(sent.latLong).isNull()
        assertThat(sent.rotationDegrees).isEqualTo(0)
    }

    @Test
    fun `six of the pictures that compress worst fit a ticket`() {
        val random = Random(1)
        val noise = IntArray(1024 * 1024) { Color.rgb(random.nextInt(256), random.nextInt(256), random.nextInt(256)) }
        val original = Bitmap.createBitmap(noise, 1024, 1024, Bitmap.Config.ARGB_8888)

        val picture = encodePicture(original.bytes(Bitmap.CompressFormat.PNG))

        assertThat(picture.bytes.size * 6).isAtMost(10 * 1024 * 1024)
        assertThat(size(picture.bytes).first).isLessThan(1024)
    }

    @Test
    fun `what is not a picture is refused`() {
        assertThrows(IllegalStateException::class.java) { encodePicture("text".encodeToByteArray()) }
    }

    private fun Bitmap.bytes(format: Bitmap.CompressFormat): ByteArray {
        val output = ByteArrayOutputStream()
        compress(format, 100, output)
        return output.toByteArray()
    }

    private fun size(bytes: ByteArray): Pair<Int, Int> {
        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        return bitmap.width to bitmap.height
    }

    private fun exif(bytes: ByteArray): ExifInterface {
        val file: File = folder.newFile()
        file.writeBytes(bytes)
        return ExifInterface(file)
    }
}
