package com.mohammeduzair.easypick.core.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.result.ResultEffect

/** Calls [onScan] once with each text the scanner sends back for [purpose]. Only usable inside an entry. */
@Composable
fun ScanResultEffect(
    purpose: ScanPurpose,
    onScan: (String) -> Unit,
) {
    ResultEffect<String>(resultKey = purpose.resultKey) { onScan(it) }
}
