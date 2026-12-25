package com.mohammeduzair.easypick.core.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

private const val MAX_SIDE = 2048
private const val MAX_PICTURES_PER_TICKET = 6

/** The server takes 10 MB for all pictures of a ticket together, so each gets an equal share. */
internal const val MAX_PICTURE_BYTES = 10 * 1024 * 1024 / MAX_PICTURES_PER_TICKET

private const val JPEG_QUALITY = 85
private const val SHRINK = 0.8f
private const val PNG_TYPE = "image/png"
private const val JPEG_TYPE = "image/jpeg"

internal class EncodedPicture(
    val mimeType: String,
    val extension: String,
    val bytes: ByteArray,
)

/**
 * The picture upright, at most [MAX_SIDE] on its longer side and [MAX_PICTURE_BYTES] in size. It is always
 * written anew, also when it is small enough: the original carries metadata such as where it was taken,
 * and the server keeps what it gets.
 */
internal fun encodePicture(original: ByteArray): EncodedPicture {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(original, 0, original.size, bounds)
    val isPng = bounds.outMimeType == PNG_TYPE
    val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG

    var bitmap = decodeUpright(original, maxOf(bounds.outWidth, bounds.outHeight))
    var bytes = bitmap.compressed(format)
    // Fewer pixels is the only way to make a PNG smaller, so both formats shrink the same way.
    while (bytes.size > MAX_PICTURE_BYTES) {
        bitmap = bitmap.transformed(Matrix().apply { setScale(SHRINK, SHRINK) })
        bytes = bitmap.compressed(format)
    }
    return if (isPng) {
        EncodedPicture(PNG_TYPE, "png", bytes)
    } else {
        EncodedPicture(JPEG_TYPE, "jpg", bytes)
    }
}

private fun decodeUpright(
    original: ByteArray,
    longerSide: Int,
): Bitmap {
    var sample = 1
    while (longerSide / (sample * 2) >= MAX_SIDE) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded =
        checkNotNull(BitmapFactory.decodeByteArray(original, 0, original.size, options)) { "Not a picture" }

    val exif = ExifInterface(ByteArrayInputStream(original))
    val scale = minOf(1f, MAX_SIDE.toFloat() / maxOf(decoded.width, decoded.height))
    val matrix =
        Matrix().apply {
            setScale(scale, scale)
            // The order matters: the orientation tag means mirrored first, then turned.
            if (exif.isFlipped) postScale(-1f, 1f)
            postRotate(exif.rotationDegrees.toFloat())
        }
    return decoded.transformed(matrix)
}

private fun Bitmap.transformed(matrix: Matrix): Bitmap =
    if (matrix.isIdentity) {
        this
    } else {
        Bitmap.createBitmap(this, 0, 0, width, height, matrix, true)
    }

private fun Bitmap.compressed(format: Bitmap.CompressFormat): ByteArray {
    val output = ByteArrayOutputStream((width * height / Byte.SIZE_BITS).coerceAtLeast(1))
    check(compress(format, JPEG_QUALITY, output)) { "The picture could not be written" }
    return output.toByteArray()
}
