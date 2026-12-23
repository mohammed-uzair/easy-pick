package com.mohammeduzair.easypick.core.datastore

import com.mohammeduzair.easypick.core.model.AppSettings
import com.mohammeduzair.easypick.core.model.Category
import com.mohammeduzair.easypick.core.model.ListFilter
import com.mohammeduzair.easypick.core.model.ProductGroup
import com.mohammeduzair.easypick.core.model.ProductType
import com.mohammeduzair.easypick.core.model.SortField
import com.mohammeduzair.easypick.core.model.ThemeSetting
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.LocalDate
import java.time.format.DateTimeParseException

/** The shape of the settings file. A field needs a default, so that an older file stays readable. */
@Serializable
internal data class StoredSettings(
    val depotCode: String = AppSettings().depotCode,
    @Serializable(with = IsoDateSerializer::class)
    val salesDate: LocalDate? = null,
    val routeGroup: ProductGroup? = null,
    val theme: ThemeSetting = AppSettings().theme,
    val soundsEnabled: Boolean = AppSettings().soundsEnabled,
    val onboardingCompleted: Boolean = AppSettings().onboardingCompleted,
    val analyticsConsent: Boolean = AppSettings().analyticsConsent,
    val routeFilter: StoredListFilter = StoredListFilter(),
    val productFilter: StoredListFilter = StoredListFilter(),
)

@Serializable
internal data class StoredListFilter(
    val sortField: SortField = ListFilter().sortField,
    val descending: Boolean = ListFilter().descending,
    val categories: Set<Category> = ListFilter().categories,
    val types: Set<ProductType> = ListFilter().types,
    val customerOnly: Boolean = ListFilter().customerOnly,
)

internal object IsoDateSerializer : KSerializer<LocalDate> {
    override val descriptor: SerialDescriptor = PrimitiveSerialDescriptor("IsoDate", PrimitiveKind.STRING)

    override fun serialize(
        encoder: Encoder,
        value: LocalDate,
    ) = encoder.encodeString(value.toString())

    override fun deserialize(decoder: Decoder): LocalDate {
        val text = decoder.decodeString()
        return try {
            LocalDate.parse(text)
        } catch (e: DateTimeParseException) {
            throw SerializationException("Not an ISO date: $text", e)
        }
    }
}

internal fun StoredSettings.toAppSettings() =
    AppSettings(
        depotCode = depotCode,
        salesDate = salesDate,
        routeGroup = routeGroup,
        theme = theme,
        soundsEnabled = soundsEnabled,
        onboardingCompleted = onboardingCompleted,
        analyticsConsent = analyticsConsent,
        routeFilter = routeFilter.toListFilter(),
        productFilter = productFilter.toListFilter(),
    )

internal fun StoredListFilter.toListFilter() = ListFilter(sortField, descending, categories, types, customerOnly)

internal fun ListFilter.toStored() = StoredListFilter(sortField, descending, categories, types, customerOnly)
