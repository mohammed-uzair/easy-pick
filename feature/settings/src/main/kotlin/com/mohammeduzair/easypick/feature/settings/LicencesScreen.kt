package com.mohammeduzair.easypick.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.designsystem.EasyPickTopBar
import com.mohammeduzair.easypick.core.designsystem.readableWidth

private const val APACHE = "Apache License 2.0"

private data class Library(
    val name: String,
    val licence: String = APACHE,
)

// The libraries shipped in the app, kept by hand in step with gradle/libs.versions.toml.
// Names of libraries and licences are not translated.
private val LIBRARIES =
    listOf(
        Library("AndroidX (Activity, AppCompat, Core, Lifecycle, Splash Screen, Profile Installer)"),
        Library("Jetpack Compose and Material 3"),
        Library("Navigation 3"),
        Library("CameraX"),
        Library("DataStore"),
        Library("Room and SQLite"),
        Library("WorkManager"),
        Library("Dagger and Hilt"),
        Library("Kotlin, coroutines, serialization and immutable collections"),
        Library("OkHttp"),
        Library("Retrofit"),
        Library("Coil"),
        Library("Timber"),
        Library("Mixpanel Android"),
        Library("json-logic-java (used by Mixpanel)", "MIT License"),
        Library("Firebase Analytics and Crashlytics", "Apache License 2.0, Android SDK License"),
        Library("ML Kit barcode scanning", "ML Kit Terms of Service"),
    )

@Composable
internal fun LicencesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            EasyPickTopBar(
                title = stringResource(R.string.settings_licences),
                onBack = onBack,
                backDescription = stringResource(R.string.settings_back),
            )
        },
    ) { innerPadding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .readableWidth()
                    .padding(EasyPickTheme.spacing.medium),
            verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.medium),
        ) {
            LIBRARIES.forEach { library ->
                Column(Modifier.semantics(mergeDescendants = true) {}) {
                    Text(library.name, style = MaterialTheme.typography.bodyLarge)
                    Text(library.licence, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun LicencesScreenPreview() {
    EasyPickTheme { LicencesScreen(onBack = {}) }
}
