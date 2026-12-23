package com.mohammeduzair.easypick.core.scanner

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.runningFold

/** @param seenAt the last frame in which each code was inside the frame of the overlay. */
internal data class ScanProgress(
    val seenAt: Map<String, Long> = emptyMap(),
    val result: String? = null,
)

/** A code counts when it is inside [area] in two frames in a row. The first one to count stays the result. */
internal fun ScanProgress.next(
    code: ScannedCode,
    area: Box,
): ScanProgress =
    when {
        result != null || code.bounds !in area -> this
        seenAt[code.text] == code.frame - 1 -> copy(result = code.text)
        else -> copy(seenAt = seenAt.filterValues { it >= code.frame - 1 } + (code.text to code.frame))
    }

/** Waits for the first code that counts, then stops collecting, which releases the camera. */
internal suspend fun Flow<ScannedCode>.firstConfirmed(area: Box): String? =
    runningFold(ScanProgress()) { progress, code -> progress.next(code, area) }
        .mapNotNull { it.result }
        .firstOrNull()

/**
 * Where [box], found in the upright image, lies within the visible part of it.
 *
 * @param crop the visible part, in the coordinates of the unrotated camera buffer.
 * @param rotation the clockwise degrees that turn the buffer upright.
 */
internal fun visibleBounds(
    box: Box,
    crop: Box,
    bufferWidth: Int,
    bufferHeight: Int,
    rotation: Int,
): Box {
    val upright =
        when (rotation) {
            90 -> {
                Box(bufferHeight - crop.bottom, crop.left, bufferHeight - crop.top, crop.right)
            }

            180 -> {
                Box(
                    bufferWidth - crop.right,
                    bufferHeight - crop.bottom,
                    bufferWidth - crop.left,
                    bufferHeight - crop.top,
                )
            }

            270 -> {
                Box(crop.top, bufferWidth - crop.right, crop.bottom, bufferWidth - crop.left)
            }

            else -> {
                crop
            }
        }
    val width = upright.right - upright.left
    val height = upright.bottom - upright.top
    return Box(
        left = (box.left - upright.left) / width,
        top = (box.top - upright.top) / height,
        right = (box.right - upright.left) / width,
        bottom = (box.bottom - upright.top) / height,
    )
}
