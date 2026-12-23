package com.lowprice.app.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class PriceMathTest {

    private fun point(id: Long, cents: Long, at: Long) = PricePoint(
        id = id,
        priceCents = cents,
        recordedAt = at,
        note = null
    )

    @Test
    fun `lowest uses every record, not the newest one`() {
        val records = listOf(
            point(1, 12_900, 1_000),
            point(2, 9_900, 2_000),
            point(3, 10_500, 3_000)
        )

        assertThat(PriceMath.lowestCents(records)).isEqualTo(9_900)
        assertThat(PriceMath.currentCents(records)).isEqualTo(10_500)
        assertThat(PriceMath.gapToLowestCents(records)).isEqualTo(600)
    }

    @Test
    fun `newest wins by recorded time then id`() {
        val records = listOf(
            point(1, 100, 5_000),
            point(2, 200, 5_000),
            point(3, 300, 4_000)
        )

        assertThat(PriceMath.newest(records)?.id).isEqualTo(2)
    }

    @Test
    fun `same price keeps the earliest record as lowest`() {
        val records = listOf(
            point(9, 1_000, 20_000),
            point(4, 1_000, 10_000)
        )

        assertThat(PriceMath.lowest(records)?.id).isEqualTo(4)
    }

    @Test
    fun `gap is zero when current price is the low`() {
        val records = listOf(
            point(1, 500, 1_000),
            point(2, 400, 2_000)
        )

        assertThat(PriceMath.gapToLowestCents(records)).isEqualTo(0)
    }

    @Test
    fun `empty history has no derived values`() {
        assertThat(PriceMath.lowestCents(emptyList())).isNull()
        assertThat(PriceMath.currentCents(emptyList())).isNull()
        assertThat(PriceMath.gapToLowestCents(emptyList())).isNull()
    }
}
