package com.mohammeduzair.easypick.core.ui

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// The date picker counts in UTC, whatever the zone of the device.
fun LocalDate.toPickerMillis(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

fun pickerDate(millis: Long): LocalDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
