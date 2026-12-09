package com.vahanbook.app.util

import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object Formatters {

    val IST_ZONE: ZoneId = ZoneId.of("Asia/Kolkata")
    val IN_LOCALE: Locale = Locale.forLanguageTag("en-IN")

    private val dateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH)

    private val shortDateFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("dd MMM", Locale.ENGLISH)

    private val monthYearFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)

    private val timeFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

    fun formatInr(amount: Double, includeDecimals: Boolean = false): String {
        val sanitized = if (abs(amount) < if (includeDecimals) 0.005 else 0.5) 0.0 else amount
        val isNegative = sanitized < 0.0
        val absValue = abs(sanitized)
        val formattedNumber = createInrNumberFormat(includeDecimals).format(absValue)
        return if (isNegative) "-₹$formattedNumber" else "₹$formattedNumber"
    }

    fun formatSignedInr(amount: Double, includeDecimals: Boolean = false): String {
        val threshold = if (includeDecimals) 0.005 else 0.5
        if (abs(amount) < threshold) return "₹0"
        val prefix = if (amount > 0.0) "+" else "-"
        val formattedNumber = createInrNumberFormat(includeDecimals).format(abs(amount))
        return "${prefix}₹$formattedNumber"
    }

    fun formatCompactInr(amount: Double, signed: Boolean = false): String {
        if (abs(amount) < 0.5) return "₹0"
        val isNegative = amount < 0.0
        val absValue = abs(amount)
        val prefix = when {
            isNegative -> "-"
            signed -> "+"
            else -> ""
        }
        val compactBody = when {
            absValue >= 1_00_00_000.0 -> "${trimTrailingZeros(absValue / 1_00_00_000.0, 2)}Cr"
            absValue >= 1_00_000.0 -> "${trimTrailingZeros(absValue / 1_00_000.0, 2)}L"
            absValue >= 1_000.0 -> "${trimTrailingZeros(absValue / 1_000.0, 1)}k"
            else -> createInrNumberFormat(includeDecimals = false).format(absValue.roundToLong())
        }
        return "${prefix}₹$compactBody"
    }

    fun formatDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        val date = Instant.ofEpochMilli(epochMillis).atZone(IST_ZONE).toLocalDate()
        return date.format(dateFormatter)
    }

    fun formatShortDate(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        val date = Instant.ofEpochMilli(epochMillis).atZone(IST_ZONE).toLocalDate()
        return date.format(shortDateFormatter)
    }

    fun formatMonthYear(epochMillis: Long): String {
        if (epochMillis <= 0L) return "—"
        val date = Instant.ofEpochMilli(epochMillis).atZone(IST_ZONE).toLocalDate()
        return date.format(monthYearFormatter)
    }

    fun formatDateTime(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return "Never"
        val zonedDateTime = Instant.ofEpochMilli(epochMillis).atZone(IST_ZONE)
        val today = Instant.ofEpochMilli(nowMillis).atZone(IST_ZONE).toLocalDate()
        val targetDate = zonedDateTime.toLocalDate()
        val timeText = zonedDateTime.format(timeFormatter)
        return when (targetDate) {
            today -> "Today, $timeText"
            today.minusDays(1) -> "Yesterday, $timeText"
            else -> "${targetDate.format(dateFormatter)}, $timeText"
        }
    }

    fun formatRelativeAge(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        if (epochMillis <= 0L) return "—"
        val diffMillis = (nowMillis - epochMillis).coerceAtLeast(0L)
        val minutes = diffMillis / 60_000L
        val hours = diffMillis / 3_600_000L
        val days = calendarDaysBetween(epochMillis, nowMillis).coerceAtLeast(0)
        return when {
            minutes < 1L -> "Just now"
            hours < 1L -> "${minutes}m ago"
            hours < 24L && days == 0 -> "${hours}h ago"
            days <= 30 -> "${days}d ago"
            else -> formatDate(epochMillis)
        }
    }

    fun formatDaysHeld(days: Int): String = "${days.coerceAtLeast(0)}d"

    fun currentIstIsoTimestamp(nowMillis: Long = System.currentTimeMillis()): String {
        return OffsetDateTime.ofInstant(Instant.ofEpochMilli(nowMillis), IST_ZONE)
            .truncatedTo(ChronoUnit.SECONDS)
            .format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        return when {
            bytes < 1024L -> "$bytes B"
            bytes < 1024L * 1024L -> "${trimTrailingZeros(bytes / 1024.0, 1)} KB"
            else -> "${trimTrailingZeros(bytes / (1024.0 * 1024.0), 2)} MB"
        }
    }

    fun sanitizeVehicleNumber(raw: String): String {
        return raw.filter { it.isLetterOrDigit() }.uppercase(Locale.ROOT)
    }

    private fun createInrNumberFormat(includeDecimals: Boolean): NumberFormat {
        return NumberFormat.getNumberInstance(IN_LOCALE).apply {
            roundingMode = RoundingMode.HALF_UP
            if (includeDecimals) {
                minimumFractionDigits = 2
                maximumFractionDigits = 2
            } else {
                minimumFractionDigits = 0
                maximumFractionDigits = 0
            }
        }
    }

    private fun trimTrailingZeros(value: Double, decimals: Int): String {
        val formatted = String.format(Locale.US, "%.${decimals}f", value)
        return if (formatted.contains('.')) {
            formatted.trimEnd('0').trimEnd('.')
        } else {
            formatted
        }
    }
}

fun calendarDaysBetween(startMillis: Long, endMillis: Long): Int {
    val startDate = Instant.ofEpochMilli(startMillis).atZone(Formatters.IST_ZONE).toLocalDate()
    val endDate = Instant.ofEpochMilli(endMillis).atZone(Formatters.IST_ZONE).toLocalDate()
    return ChronoUnit.DAYS.between(startDate, endDate).toInt()
}
