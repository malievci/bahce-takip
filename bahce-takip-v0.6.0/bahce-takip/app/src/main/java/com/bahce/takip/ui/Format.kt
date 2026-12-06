package com.bahce.takip.ui

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val trFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("tr-TR"))

/** "2026-12-25" veya "2026-12-25T09:30:00" -> "25 Aralık 2026" */
fun formatDate(iso: String?): String =
    iso?.let { runCatching { LocalDate.parse(it.take(10)).format(trFormatter) }.getOrDefault(it) }.orEmpty()
