package com.lowprice.app.monitor

import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.Product

/**
 * Reserved seam for future automatic price monitoring.
 *
 * The app currently only records prices the user enters or imports. When a real
 * scraper/service is added, implement this interface and let the UI call
 * [PriceMonitor.refresh]; no database schema change is required because observed
 * quotes can be inserted as ordinary [com.lowprice.app.domain.PricePoint] rows.
 */
interface PriceMonitor {

    val displayName: String

    fun supports(platform: Platform): Boolean

    /** Returns null when the platform blocks automated reads or no quote is found. */
    suspend fun refresh(product: Product): PriceQuote?
}

data class PriceQuote(
    val priceCents: Long,
    val observedAt: Long,
    val source: String
)

/** Explicit placeholder so no hidden network calls are made in this version. */
class ManualOnlyPriceMonitor : PriceMonitor {

    override val displayName: String = "手动记录"

    override fun supports(platform: Platform): Boolean = false

    override suspend fun refresh(product: Product): PriceQuote? = null
}
