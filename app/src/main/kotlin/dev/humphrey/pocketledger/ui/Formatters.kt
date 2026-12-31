package dev.humphrey.pocketledger.ui

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Money is stored as integer cents; only the UI deals in decimals. */
fun formatMoney(cents: Long): String = NumberFormat.getCurrencyInstance().format(cents / 100.0)

fun currencySymbol(): String =
    NumberFormat.getCurrencyInstance().currency?.symbol ?: "$"

fun amountForInput(cents: Long): String =
    if (cents % 100L == 0L) (cents / 100L).toString()
    else BigDecimal(cents).movePointLeft(2).stripTrailingZeros().toPlainString()

fun parseAmountToCents(text: String): Long? {
    val cleaned = text.trim().replace(" ", "")
    if (cleaned.isEmpty()) return null
    // Accept "12.34", "12,34" and "1,234.56". A comma is a thousands separator
    // when a dot is present or when it groups exactly three digits.
    val normalized = when {
        cleaned.contains('.') -> cleaned.replace(",", "")
        cleaned.matches(Regex("^\\d{1,3}(,\\d{3})+$")) -> cleaned.replace(",", "")
        else -> cleaned.replace(',', '.')
    }
    return runCatching {
        BigDecimal(normalized).movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
    }.getOrNull()
}

fun monthLabel(month: YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))

fun shortMonthLabel(month: YearMonth): String =
    month.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault()))

fun dayLabel(epochDay: Long): String {
    val date = LocalDate.ofEpochDay(epochDay)
    val today = LocalDate.now()
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
    }
}

fun dateLabel(date: LocalDate): String =
    date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

/** Escapes a value for CSV output. */
fun csvEscape(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n')) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }
