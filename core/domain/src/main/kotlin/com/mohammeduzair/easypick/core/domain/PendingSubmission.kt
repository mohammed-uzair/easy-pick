package com.mohammeduzair.easypick.core.domain

/** A submitted route that has not reached the server yet. */
data class PendingSubmission(
    val routeNumber: Int,
    val state: SubmissionState,
    val errorCode: ApiErrorCode?,
)

enum class SubmissionState { PENDING, FAILED }
