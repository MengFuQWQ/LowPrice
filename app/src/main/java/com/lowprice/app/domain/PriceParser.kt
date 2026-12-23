package com.lowprice.app.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Prices are stored as integer cents to avoid floating point drift. The parser is
 * deliberately stricter than [String.toDoubleOrNull] so malformed imports cannot
 * silently become a different price.
 */
object PriceParser {

    const val MAX_PRICE_CENTS: Long = 9_999_999_900L

    private val allowedInput = Regex("""^\d{1,8}([.]\d{0,2})?$""")

    fun parseToCents(raw: String): Long? {
        var value = raw.trim()
            .replace("¥", "")
            .replace("￥", "")
            .replace(",", "")
            .replace("，", "")
            .replace(" ", "")
        if (value.startsWith(".")) value = "0$value"
        if (value.isEmpty() || !allowedInput.matches(value)) return null

        val decimal = value.toBigDecimalOrNull() ?: return null
        val cents = try {
            decimal.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY).longValueExact()
        } catch (_: ArithmeticException) {
            return null
        }
        return cents.takeIf { it in 1..MAX_PRICE_CENTS }
    }

    fun normalizeInput(raw: String): String {
        val filtered = raw.filterIndexed { index, char ->
            char.isDigit() || (char == '.' && !raw.take(index).contains('.'))
        }
        val dotIndex = filtered.indexOf('.')
        return if (dotIndex >= 0 && filtered.length - dotIndex - 1 > 2) {
            filtered.substring(0, dotIndex + 3)
        } else {
            filtered
        }
    }
}

object PriceFormatter {

    /** 12900 -> "129", 12950 -> "129.50" */
    fun compact(cents: Long): String {
        val yuan = cents / 100
        val fen = (cents % 100).toInt()
        return if (fen == 0) group(yuan) else "${group(yuan)}.${fen.toString().padStart(2, '0')}"
    }

    /** 12900 -> "129.00" */
    fun detailed(cents: Long): String {
        val yuan = cents / 100
        val fen = (cents % 100).toInt()
        return "${group(yuan)}.${fen.toString().padStart(2, '0')}"
    }

    fun inputValue(cents: Long): String = detailed(cents)

    private fun group(value: Long): String =
        String.format(java.util.Locale.US, "%,d", value)
}
