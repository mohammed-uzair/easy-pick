package com.mohammeduzair.easypick.core.data

import com.mohammeduzair.easypick.core.domain.AppError
import com.mohammeduzair.easypick.core.domain.Outcome

/** A failure that the same request may get past later. */
internal fun Outcome<Unit>.isWorthRetrying(): Boolean =
    this is Outcome.Failure &&
        (error == AppError.Offline || error == AppError.Timeout || error == AppError.ServerFailure)
