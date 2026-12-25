package com.mohammeduzair.easypick.core.ui

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.mohammeduzair.easypick.core.domain.ApiErrorCode
import com.mohammeduzair.easypick.core.domain.AppError
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [37], application = Application::class)
class UiTextTest {
    private val resources = ApplicationProvider.getApplicationContext<Application>().resources

    private val expected: Map<AppError, Int> =
        mapOf(
            AppError.Offline to R.string.error_offline,
            AppError.Timeout to R.string.error_timeout,
            AppError.ServerFailure to R.string.error_server,
            AppError.Unexpected(IllegalStateException("secret detail")) to R.string.error_unexpected,
            AppError.Api(ApiErrorCode.INVALID_REQUEST) to R.string.error_invalid_request,
            AppError.Api(ApiErrorCode.ROUTE_NOT_FOUND) to R.string.error_route_not_found,
            AppError.Api(ApiErrorCode.DEPOT_NOT_FOUND) to R.string.error_depot_not_found,
            AppError.Api(ApiErrorCode.ROUTE_LOCKED) to R.string.error_route_locked,
            AppError.Api(ApiErrorCode.ROUTE_ALREADY_SERVED) to R.string.error_route_already_served,
            AppError.Api(ApiErrorCode.LOCK_REQUIRED) to R.string.error_lock_required,
            AppError.Api(ApiErrorCode.NOTHING_PICKED) to R.string.error_nothing_picked,
            AppError.Api(ApiErrorCode.UNKNOWN_PRODUCT) to R.string.error_unknown_product,
            AppError.Api(ApiErrorCode.PAYLOAD_TOO_LARGE) to R.string.error_payload_too_large,
            AppError.Api(ApiErrorCode.UNKNOWN) to R.string.error_refused,
        )

    @Test
    fun `every error has its own text`() {
        expected.forEach { (error, id) -> assertThat(error.toUiText()).isEqualTo(UiText.Resource(id)) }
        assertThat(expected.keys.filterIsInstance<AppError.Api>().map { it.code })
            .containsExactlyElementsIn(ApiErrorCode.entries)
        assertThat(expected.keys.map { it.toUiText().resolve(resources) }.toSet()).hasSize(expected.size)
    }

    @Test
    fun `exception text is never shown`() {
        val text = AppError.Unexpected(IllegalStateException("secret detail")).toUiText().resolve(resources)

        assertThat(text).doesNotContain("secret detail")
    }

    @Test
    fun `resources, plurals and plain text resolve with their arguments`() {
        val spoken = UiText.Resource(R.string.quantity_spoken, listOf("a", "b"))

        assertThat(spoken.resolve(resources)).isEqualTo("a, b")
        assertThat(UiText.Plural(R.plurals.quantity_crates, 1).resolve(resources)).isEqualTo("1 crate")
        assertThat(UiText.Plural(R.plurals.quantity_crates, 4).resolve(resources)).isEqualTo("4 crates")
        assertThat(UiText.Plain("North").resolve(resources)).isEqualTo("North")
    }
}
