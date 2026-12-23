package com.mohammeduzair.easypick.core.navigation

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Test

class KeysTest {
    private inline fun <reified T> assertSurvives(key: T) {
        assertThat(Json.decodeFromString<T>(Json.encodeToString(key))).isEqualTo(key)
    }

    @Test
    fun `every key survives serialisation`() {
        assertSurvives(OnboardingKey)
        assertSurvives(HomeKey)
        assertSurvives(RoutesKey)
        assertSurvives(ProductsKey(routeNumber = 140))
        assertSurvives(PickKey(routeNumber = 140, productNumber = 7))
        assertSurvives(StatisticsKey)
        assertSurvives(SettingsKey)
        assertSurvives(ComponentCatalogueKey)
        assertSurvives(LicencesKey)
        assertSurvives(TicketKey)
        ScanPurpose.entries.forEach { assertSurvives(ScannerKey(it)) }
    }

    @Test
    fun `each scan purpose has its own result key`() {
        assertThat(ScanPurpose.entries.map { it.resultKey }).containsNoDuplicates()
    }
}
