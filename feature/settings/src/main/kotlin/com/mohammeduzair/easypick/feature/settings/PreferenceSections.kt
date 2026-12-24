package com.mohammeduzair.easypick.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.dropUnlessResumed
import com.mohammeduzair.easypick.core.designsystem.EasyPickTheme
import com.mohammeduzair.easypick.core.model.ThemeSetting

@Composable
internal fun AppearanceSection(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(EasyPickTheme.spacing.small)) {
        SectionTitle(R.string.settings_appearance)
        ChoiceRow(
            title = R.string.settings_theme,
            options = ThemeSetting.entries.map { it to it.label() },
            selected = state.theme,
            onSelect = { onIntent(SettingsIntent.ThemeSelected(it)) },
        )
        ChoiceRow(
            title = R.string.settings_language,
            options = LanguageOption.entries.map { it to it.label() },
            selected = state.language,
            onSelect = { onIntent(SettingsIntent.LanguageSelected(it)) },
        )
    }
}

@Composable
internal fun BehaviourSection(
    state: SettingsState,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SectionTitle(R.string.settings_behaviour)
        SwitchRow(
            title = R.string.settings_sounds,
            checked = state.soundsEnabled,
            onCheckedChange = { onIntent(SettingsIntent.SoundsChanged(it)) },
        )
        SwitchRow(
            title = R.string.settings_analytics,
            checked = state.analyticsConsent,
            onCheckedChange = { onIntent(SettingsIntent.AnalyticsChanged(it)) },
            explanation = R.string.settings_analytics_explanation,
        )
    }
}

@Composable
internal fun AboutSection(
    version: String,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        SectionTitle(R.string.settings_about)
        VersionRow(version)
        AboutRow(R.string.settings_repository, AboutItem.REPOSITORY, onIntent)
        AboutRow(R.string.settings_report_problem, AboutItem.REPORT_PROBLEM, onIntent)
        AboutRow(R.string.settings_licences, AboutItem.LICENCES, onIntent)
        AboutRow(R.string.settings_components, AboutItem.COMPONENTS, onIntent)
    }
}

@Composable
private fun VersionRow(
    version: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .semantics(mergeDescendants = true) {}
            .padding(horizontal = EasyPickTheme.spacing.medium, vertical = EasyPickTheme.spacing.small),
    ) {
        Text(stringResource(R.string.settings_version), style = MaterialTheme.typography.bodyLarge)
        Text(version, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun AboutRow(
    @StringRes title: Int,
    item: AboutItem,
    onIntent: (SettingsIntent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // dropUnlessResumed ignores a tap that arrives while the next screen is already sliding in.
    val onClick = dropUnlessResumed { onIntent(SettingsIntent.AboutClicked(item)) }
    ListItem(onClick = onClick, modifier = modifier) { Text(stringResource(title)) }
}

@StringRes
private fun ThemeSetting.label(): Int =
    when (this) {
        ThemeSetting.SYSTEM -> R.string.settings_system
        ThemeSetting.LIGHT -> R.string.settings_theme_light
        ThemeSetting.DARK -> R.string.settings_theme_dark
    }

@StringRes
private fun LanguageOption.label(): Int =
    when (this) {
        LanguageOption.SYSTEM -> R.string.settings_system
        LanguageOption.ENGLISH -> R.string.settings_language_english
        LanguageOption.ARABIC -> R.string.settings_language_arabic
    }
