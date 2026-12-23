package com.lowprice.app.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PriceParserTest {

    @Test
    fun `parses yuan with optional decimals`() {
        assertThat(PriceParser.parseToCents("129")).isEqualTo(12_900)
        assertThat(PriceParser.parseToCents("129.5")).isEqualTo(12_950)
        assertThat(PriceParser.parseToCents("129.50")).isEqualTo(12_950)
        assertThat(PriceParser.parseToCents("¥1,299.99")).isEqualTo(129_999)
    }

    @Test
    fun `rejects empty, zero and malformed values`() {
        assertThat(PriceParser.parseToCents("")).isNull()
        assertThat(PriceParser.parseToCents("0")).isNull()
        assertThat(PriceParser.parseToCents("0.00")).isNull()
        assertThat(PriceParser.parseToCents("12.345")).isNull()
        assertThat(PriceParser.parseToCents("abc")).isNull()
        assertThat(PriceParser.parseToCents("12..5")).isNull()
        assertThat(PriceParser.parseToCents("-12")).isNull()
    }

    @Test
    fun `accepts cents and enforces the maximum`() {
        assertThat(PriceParser.parseToCents("0.01")).isEqualTo(1)
        assertThat(PriceParser.parseToCents("99999999")).isEqualTo(9_999_999_900)
        assertThat(PriceParser.parseToCents("100000000")).isNull()
    }

    @Test
    fun `normalizes pasted input`() {
        assertThat(PriceParser.normalizeInput("¥1,29a9.9.9")).isEqualTo("1299.99")
        assertThat(PriceParser.normalizeInput(".5")).isEqualTo(".5")
        assertThat(PriceParser.normalizeInput("12.3456")).isEqualTo("12.34")
    }

    @Test
    fun `formats prices for display`() {
        assertThat(PriceFormatter.compact(129_900)).isEqualTo("1,299")
        assertThat(PriceFormatter.compact(129_950)).isEqualTo("1,299.50")
        assertThat(PriceFormatter.detailed(129_900)).isEqualTo("1,299.00")
    }
}
