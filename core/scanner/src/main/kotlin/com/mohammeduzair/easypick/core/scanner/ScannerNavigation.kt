package com.mohammeduzair.easypick.core.scanner

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.result.LocalResultEventBus
import com.mohammeduzair.easypick.core.navigation.EntryBuilder
import com.mohammeduzair.easypick.core.navigation.ScannerKey
import com.mohammeduzair.easypick.core.navigation.resultKey
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityRetainedComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(ActivityRetainedComponent::class)
internal object ScannerNavigation {
    @Provides
    @IntoSet
    fun entries(): EntryBuilder =
        { navigator ->
            entry<ScannerKey> { key ->
                val resultBus = LocalResultEventBus.current
                ScannerScreen(
                    onResult = { text ->
                        resultBus.sendResult(resultKey = key.purpose.resultKey, result = text)
                        navigator.goBack()
                    },
                    onClose = dropUnlessResumed { navigator.goBack() },
                )
            }
        }
}
