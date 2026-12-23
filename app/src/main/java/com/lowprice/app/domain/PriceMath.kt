package com.lowprice.app.domain

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Price analysis is intentionally pure: the historical low must always be derived
 * from every stored record, never from a cached "lowest" column.
 */
object PriceMath {

    fun unitPriceCents(totalCents: Long, quantity: Double): Long? {
        if (!quantity.isFinite() || quantity <= 0.0) return null
        return BigDecimal.valueOf(totalCents)
            .divide(BigDecimal.valueOf(quantity), 0, RoundingMode.HALF_UP).longValueExact()
    }

    fun totalPriceCents(unitCents: Long, quantity: Double): Long? {
        if (!quantity.isFinite() || quantity <= 0.0) return null
        return BigDecimal.valueOf(unitCents).multiply(BigDecimal.valueOf(quantity))
            .setScale(0, RoundingMode.HALF_UP).longValueExact()
    }

    fun newest(records: List<PricePoint>): PricePoint? =
        records.maxWithOrNull(compareBy<PricePoint> { it.recordedAt }.thenBy { it.id })

    fun lowest(records: List<PricePoint>): PricePoint? =
        records.minWithOrNull(
            compareBy<PricePoint> { it.priceCents }
                .thenBy { it.recordedAt }
                .thenBy { it.id }
        )

    fun lowestCents(records: List<PricePoint>): Long? = lowest(records)?.priceCents

    fun currentCents(records: List<PricePoint>): Long? = newest(records)?.priceCents

    fun gapToLowestCents(records: List<PricePoint>): Long? {
        val current = currentCents(records) ?: return null
        val lowest = lowestCents(records) ?: return null
        return (current - lowest).coerceAtLeast(0L)
    }

    fun newestFirst(records: List<PricePoint>): List<PricePoint> =
        records.sortedWith(
            compareByDescending<PricePoint> { it.recordedAt }.thenByDescending { it.id }
        )

    fun oldestFirst(records: List<PricePoint>): List<PricePoint> =
        records.sortedWith(
            compareBy<PricePoint> { it.recordedAt }.thenBy { it.id }
        )
}
