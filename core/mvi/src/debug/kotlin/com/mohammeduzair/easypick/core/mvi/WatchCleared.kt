package com.mohammeduzair.easypick.core.mvi

import androidx.lifecycle.ViewModel
import leakcanary.AppWatcher

internal fun ViewModel.watchCleared() {
    // Not installed in JVM tests, where watching would throw.
    if (AppWatcher.isInstalled) {
        AppWatcher.objectWatcher.expectWeaklyReachable(this, "${javaClass.name} received ViewModel#onCleared()")
    }
}
