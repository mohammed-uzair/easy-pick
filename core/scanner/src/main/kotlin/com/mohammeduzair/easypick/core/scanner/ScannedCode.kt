package com.mohammeduzair.easypick.core.scanner

/** A rectangle in the coordinates of whoever made it. */
internal data class Box(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    operator fun contains(other: Box): Boolean =
        other.left >= left && other.top >= top && other.right <= right && other.bottom <= bottom
}

/**
 * One code seen in one camera frame.
 *
 * @param bounds its place in the visible preview, from 0 to 1 on both axes.
 * @param frame counts the analysed frames, those without a code too.
 */
internal data class ScannedCode(
    val text: String,
    val bounds: Box,
    val frame: Long,
)

/** The cut-out of the overlay, in the same 0 to 1 coordinates as [ScannedCode.bounds]. */
internal val ScanFrame = Box(left = 0.1f, top = 0.275f, right = 0.9f, bottom = 0.725f)
