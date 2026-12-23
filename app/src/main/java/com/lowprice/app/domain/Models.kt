package com.lowprice.app.domain

import kotlin.math.roundToLong

/** Treat the optional display prefix as decoration, keeping old database rows intact. */
fun String.normalizedTag(): String = trim().trimStart('#', '＃').trim().take(8)

data class Product(
    val id: Long,
    val name: String,
    val imagePath: String?,
    val platform: Platform,
    val productUrl: String?,
    val createdAt: Long,
    val updatedAt: Long,
    /** Rows with the same groupId are specifications of one product. */
    val groupId: String,
    val specName: String,
    /** How many units one purchase of this specification contains. */
    val quantity: Double,
    /** Seller / store for this specification. */
    val merchant: String = "",
    /** User-defined tag for the whole product group (not per spec). */
    val tag: String = ""
) {
    val isDefaultSpec: Boolean
        get() = specName == DEFAULT_SPEC_NAME

    val quantityLabel: String
        get() = formatQuantity(quantity)

    val merchantLabel: String
        get() = merchant.ifBlank { "未标注商家" }

    companion object {
        const val DEFAULT_SPEC_NAME = "默认规格"
    }
}

data class PricePoint(
    val id: Long,
    val priceCents: Long,
    val recordedAt: Long,
    val note: String?,
    val source: PriceSource? = null
)

/** Price facts for one specification (one product row). */
data class SpecSummary(
    val product: Product,
    val currentPriceCents: Long?,
    val lowestPriceCents: Long?,
    val latestRecordedAt: Long?,
    val recordCount: Int
) {
    val unitPriceCents: Long?
        get() = currentPriceCents?.let { PriceMath.unitPriceCents(it, product.quantity) }

    val gapToLowestCents: Long?
        get() = if (currentPriceCents != null && lowestPriceCents != null) {
            (currentPriceCents - lowestPriceCents).coerceAtLeast(0L)
        } else {
            null
        }
}

internal fun List<SpecSummary>.latestSpec(): SpecSummary? =
    maxWithOrNull(compareBy<SpecSummary> { it.latestRecordedAt }.thenBy { it.product.id })

/** One product family, with all of its specifications. */
data class ProductSummary(
    val product: Product,
    val currentPriceCents: Long?,
    val lowestPriceCents: Long?,
    val latestRecordedAt: Long?,
    val recordCount: Int,
    val specs: List<SpecSummary> = emptyList()
) {
    val gapToLowestCents: Long?
        get() = if (currentPriceCents != null && lowestPriceCents != null) {
            (currentPriceCents - lowestPriceCents).coerceAtLeast(0L)
        } else {
            null
        }

    val isAtLowest: Boolean
        get() = currentPriceCents != null && currentPriceCents == lowestPriceCents

    val specCount: Int
        get() = specs.size.coerceAtLeast(1)

    val primarySpec: SpecSummary?
        get() = specs.latestSpec()

    val unitPriceCents: Long?
        get() = primarySpec?.unitPriceCents
}

data class ProductDetailData(
    val product: Product,
    /** Newest first, for the selected specification. */
    val records: List<PricePoint>,
    val currentPriceCents: Long?,
    val lowestPriceCents: Long?,
    val latestRecordedAt: Long?,
    /** Every specification of this product, ordered by creation. */
    val specs: List<SpecSummary> = emptyList(),
    val overallLowestCents: Long? = lowestPriceCents
) {
    val gapToLowestCents: Long?
        get() = if (currentPriceCents != null && lowestPriceCents != null) {
            (currentPriceCents - lowestPriceCents).coerceAtLeast(0L)
        } else {
            null
        }

    val isAtLowest: Boolean
        get() = currentPriceCents != null && currentPriceCents == lowestPriceCents

    /** Oldest first, ready for charting. */
    val chronologicalRecords: List<PricePoint>
        get() = records.asReversed()

    val selectedSpec: SpecSummary?
        get() = specs.firstOrNull { it.product.id == product.id }

    val specCount: Int
        get() = specs.size.coerceAtLeast(1)
}

data class LibraryStats(
    val productCount: Int,
    val recordCount: Int
)

data class CalculationRecord(
    val id: Long,
    val mode: String,
    val expression: String,
    val result: String,
    val createdAt: Long
)

enum class SortOption(val storageKey: String, val label: String) {
    RECENT("recent", "最近记录"),
    PRICE_ASC("price_asc", "现价从低到高"),
    PRICE_DESC("price_desc", "现价从高到低"),
    LOWEST_ASC("lowest_asc", "历史低价");

    companion object {
        fun fromStorage(value: String?): SortOption =
            entries.firstOrNull { it.storageKey == value } ?: RECENT
    }
}

enum class ThemeMode(val storageKey: String, val label: String) {
    SYSTEM("system", "跟随系统"),
    LIGHT("light", "浅色"),
    DARK("dark", "深色");

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromStorage(value: String?): ThemeMode =
            entries.firstOrNull { it.storageKey == value } ?: SYSTEM
    }
}

data class AppSettings(
    val defaultPlatform: Platform = Platform.TAOBAO,
    val defaultSort: SortOption = SortOption.RECENT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
)

fun formatQuantity(value: Double): String {
    if (value <= 0.0) return "1"
    val rounded = value.roundToLong()
    return if (kotlin.math.abs(value - rounded) < 0.0001) {
        rounded.toString()
    } else {
        String.format(java.util.Locale.CHINA, "%.3f", value).trimEnd('0').trimEnd('.')
    }
}
