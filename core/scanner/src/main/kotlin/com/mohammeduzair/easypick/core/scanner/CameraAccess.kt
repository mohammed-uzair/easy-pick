package com.mohammeduzair.easypick.core.scanner

/** What the screen shows, decided by the camera and its permission. */
internal enum class CameraAccess {
    /** Not asked yet: say what the camera is for, then ask. */
    EXPLAIN,

    /** Refused once: the system still lets the app ask again. */
    ASK,

    /** The system no longer shows its dialog, only the settings can change it. */
    DENIED,
    NO_CAMERA,
    GRANTED,
}

internal fun cameraAccess(
    hasCamera: Boolean,
    isGranted: Boolean,
    shouldShowRationale: Boolean,
    wasRefused: Boolean,
): CameraAccess =
    when {
        !hasCamera -> CameraAccess.NO_CAMERA
        isGranted -> CameraAccess.GRANTED
        shouldShowRationale -> CameraAccess.ASK
        wasRefused -> CameraAccess.DENIED
        else -> CameraAccess.EXPLAIN
    }
