package com.lowprice.app.data

import com.lowprice.app.domain.normalizedTag
import androidx.room.withTransaction
import com.lowprice.app.domain.AppSettings
import com.lowprice.app.domain.CalculationRecord
import com.lowprice.app.domain.LibraryStats
import com.lowprice.app.domain.latestSpec
import com.lowprice.app.domain.Platform
import com.lowprice.app.domain.PriceMath
import com.lowprice.app.domain.PricePoint
import com.lowprice.app.domain.PriceSource
import com.lowprice.app.domain.Product
import com.lowprice.app.domain.ProductDetailData
import com.lowprice.app.domain.ProductSummary
import com.lowprice.app.domain.ShareBundle
import com.lowprice.app.domain.ShareCodec
import com.lowprice.app.domain.ShareProduct
import com.lowprice.app.domain.ShareRecord
import com.lowprice.app.domain.ShareSpec
import com.lowprice.app.domain.ImportSummary
import com.lowprice.app.domain.SortOption
import com.lowprice.app.domain.SpecSummary
import com.lowprice.app.domain.ThemeMode
import java.util.UUID
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

data class LibraryFilter(
    val query: String,
    val platform: Platform?,
    val tag: String?,
    val sort: SortOption
)

data class NewSpec(
    val name: String,
    val quantity: Double,
    val priceCents: Long,
    val merchant: String = "",
    val source: PriceSource? = null
)

data class NewProduct(
    val name: String,
    val imagePath: String?,
    val platform: Platform,
    val productUrl: String?,
    val recordedAt: Long,
    val specs: List<NewSpec>,
    val tag: String = ""
)

data class NewPrice(
    val productId: Long,
    val priceCents: Long,
    val recordedAt: Long,
    val note: String? = null,
    val source: PriceSource? = null
)

class ProductRepository(
    private val database: AppDatabase,
    private val settingsStore: SettingsStore
) {

    private val dao = database.productDao()

    val settings: Flow<AppSettings> = settingsStore.settings

    fun observeLibrary(filters: Flow<LibraryFilter>): Flow<List<ProductSummary>> {
        val library = dao.observeStats().map { rows ->
            rows.groupBy { it.product.effectiveGroupId() }.values.map { it.toProductSummary() }
        }
        return combine(library, filters) { summaries, (query, platform, tag, sort) ->
            val needle = query.trim().lowercase()
            summaries.asSequence()
                .filter { summary ->
                    platform == null || summary.product.platform == platform
                }
                .filter { summary ->
                    tag.isNullOrBlank() || summary.product.tag == tag
                }
                .filter { summary ->
                    needle.isEmpty() ||
                        summary.product.name.lowercase().contains(needle) ||
                        summary.product.productUrl.orEmpty().lowercase().contains(needle) ||
                        summary.specs.any { it.product.specName.lowercase().contains(needle) }
                }
                .sortedWith(sort.comparator())
                .toList()
        }.flowOn(Dispatchers.Default)
    }

    fun observeLibraryStats(): Flow<LibraryStats> = dao.observeTotals().map {
        LibraryStats(productCount = it.productCount, recordCount = it.recordCount)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun observeProductDetail(productId: Long): Flow<ProductDetailData?> =
        dao.observeProduct(productId).flatMapLatest { entity ->
            if (entity == null) {
                flowOf(null)
            } else {
                combine(
                    dao.observeRecords(productId),
                    dao.observeGroupStats(entity.effectiveGroupId())
                ) { records, groupRows ->
                    val points = records.map { it.toDomain() }
                    val specs = groupRows.map { it.toSpecSummary() }
                    val overallLowest = groupRows.mapNotNull { it.lowestPriceCents }.minOrNull()
                    ProductDetailData(
                        product = entity.toDomain(),
                        records = points,
                        currentPriceCents = PriceMath.currentCents(points),
                        lowestPriceCents = PriceMath.lowestCents(points),
                        latestRecordedAt = PriceMath.newest(points)?.recordedAt,
                        specs = specs,
                        overallLowestCents = overallLowest
                    )
                }
            }
        }

    suspend fun getProduct(productId: Long): Product? =
        dao.getProduct(productId)?.toDomain()

    suspend fun createProduct(input: NewProduct): Long {
        require(input.name.isNotBlank()) { "商品名称不能为空" }
        require(input.specs.isNotEmpty()) { "至少需要一个规格" }
        input.specs.forEach {
            require(it.priceCents > 0) { "价格必须大于 0" }
            require(it.quantity > 0.0) { "数量必须大于 0" }
        }
        val now = System.currentTimeMillis()
        val name = input.name.trim()
        val url = input.productUrl?.trim()?.takeIf { it.isNotEmpty() }
        val groupId = UUID.randomUUID().toString()
        val tag = input.tag.normalizedTag()
        return database.withTransaction {
            var firstId = -1L
            input.specs.forEachIndexed { index, spec ->
                val specName = spec.name.trim().ifEmpty {
                    if (input.specs.size == 1) Product.DEFAULT_SPEC_NAME else "规格 ${index + 1}"
                }
                val productId = dao.insertProduct(
                    ProductEntity(
                        name = name,
                        imagePath = input.imagePath,
                        platform = input.platform.storageKey,
                        productUrl = url,
                        createdAt = now,
                        updatedAt = now,
                        groupId = groupId,
                        specName = specName,
                        merchant = spec.merchant.trim(),
                        tag = tag,
                        quantity = spec.quantity
                    )
                )
                if (index == 0) firstId = productId
                dao.insertRecord(
                    PriceRecordEntity(
                        productId = productId,
                        priceCents = spec.priceCents,
                        recordedAt = input.recordedAt,
                        note = null,
                        source = spec.source?.storageKey.orEmpty(),
                        createdAt = now
                    )
                )
            }
            firstId
        }
    }

    suspend fun addSpec(
        baseProductId: Long,
        specName: String,
        quantity: Double,
        priceCents: Long,
        recordedAt: Long,
        source: PriceSource? = null,
        merchant: String = ""
    ): Long {
        require(priceCents > 0) { "价格必须大于 0" }
        require(quantity > 0.0) { "数量必须大于 0" }
        return database.withTransaction {
            val base = dao.getProduct(baseProductId) ?: error("商品不存在")
            val now = System.currentTimeMillis()
            val id = dao.insertProduct(
                base.copy(
                    id = 0,
                    specUuid = UUID.randomUUID().toString(),
                    groupId = base.effectiveGroupId(),
                    specName = specName.trim().ifEmpty { "新规格" },
                    merchant = merchant.trim(),
                    quantity = quantity,
                    createdAt = now,
                    updatedAt = now
                )
            )
            dao.insertRecord(
                PriceRecordEntity(
                    productId = id,
                    priceCents = priceCents,
                    recordedAt = recordedAt,
                    note = null,
                    source = source?.storageKey.orEmpty(),
                    createdAt = now
                )
            )
            dao.touchGroup(base.effectiveGroupId(), now)
            id
        }
    }

    suspend fun addPrice(input: NewPrice): Long {
        require(input.priceCents > 0) { "价格必须大于 0" }
        return database.withTransaction {
            val product = dao.getProduct(input.productId)
            val recordId = dao.insertRecord(
                PriceRecordEntity(
                    productId = input.productId,
                    priceCents = input.priceCents,
                    recordedAt = input.recordedAt,
                    note = input.note?.trim()?.takeIf { it.isNotEmpty() },
                    source = input.source?.storageKey.orEmpty(),
                    createdAt = System.currentTimeMillis()
                )
            )
            val now = System.currentTimeMillis()
            dao.touchProduct(input.productId, now)
            product?.let { dao.touchGroup(it.effectiveGroupId(), now) }
            recordId
        }
    }

    suspend fun deleteRecord(recordId: Long, productId: Long) {
        database.withTransaction {
            val product = dao.getProduct(productId)
            dao.deleteRecord(recordId)
            val now = System.currentTimeMillis()
            dao.touchProduct(productId, now)
            product?.let { dao.touchGroup(it.effectiveGroupId(), now) }
        }
    }

    /** Deletes the whole product family and returns its image path, if any. */
    suspend fun deleteProduct(productId: Long): String? {
        return database.withTransaction {
            val product = dao.getProduct(productId) ?: return@withTransaction null
            val groupId = product.effectiveGroupId()
            dao.deletePkEntriesForGroup(groupId)
            dao.deleteGroup(groupId)
            product.imagePath
        }
    }

    suspend fun setGroupImage(productId: Long, path: String?): String? {
        return database.withTransaction {
            val product = dao.getProduct(productId) ?: return@withTransaction null
            val groupId = product.effectiveGroupId()
            val oldPath = dao.getGroupProducts(groupId).firstNotNullOfOrNull { it.imagePath }
            dao.updateGroupImage(groupId, path, System.currentTimeMillis())
            oldPath
        }
    }

    suspend fun updateRecord(
        recordId: Long,
        priceCents: Long,
        recordedAt: Long,
        note: String?,
        source: PriceSource?
    ): Boolean {
        require(priceCents > 0) { "价格必须大于 0" }
        return database.withTransaction {
            val record = dao.getRecord(recordId) ?: return@withTransaction false
            dao.updateRecord(
                recordId = recordId,
                priceCents = priceCents,
                recordedAt = recordedAt,
                note = note,
                source = source?.storageKey.orEmpty()
            )
            val product = dao.getProduct(record.productId)
            if (product != null) {
                val now = System.currentTimeMillis()
                dao.touchProduct(product.id, now)
                dao.touchGroup(product.effectiveGroupId(), now)
            }
            true
        }
    }

    fun observeCalculations(): Flow<List<CalculationRecord>> =
        database.calculationDao().observeHistory().map { rows ->
            rows.map {
                CalculationRecord(
                    id = it.id,
                    mode = it.mode,
                    expression = it.expression,
                    result = it.result,
                    createdAt = it.createdAt
                )
            }
        }

    suspend fun saveCalculation(mode: String, expression: String, result: String) {
        database.calculationDao().insert(
            CalculationEntity(
                mode = mode,
                expression = expression,
                result = result,
                createdAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCalculations(ids: List<Long>) {
        if (ids.isNotEmpty()) database.calculationDao().deleteByIds(ids)
    }

    suspend fun clearCalculations() {
        database.calculationDao().clear()
    }

    suspend fun setDefaultPlatform(platform: Platform) =
        settingsStore.setDefaultPlatform(platform)

    suspend fun setDefaultSort(sort: SortOption) =
        settingsStore.setDefaultSort(sort)

    suspend fun setThemeMode(mode: ThemeMode) =
        settingsStore.setThemeMode(mode)

    val customTags: Flow<List<String>> =
        combine(settingsStore.customTags, dao.observeProductTags()) { saved, used ->
            (saved + used).map { it.normalizedTag() }.filter { it.isNotEmpty() }.distinct().sorted()
        }

    suspend fun addCustomTag(tag: String) = settingsStore.addCustomTag(tag)

    suspend fun setGroupTag(productId: Long, tag: String): Boolean {
        val product = dao.getProduct(productId) ?: return false
        dao.updateGroupTag(product.effectiveGroupId(), tag.normalizedTag(), System.currentTimeMillis())
        return true
    }

    /** Export selected product groups as a compact encrypted share code. Images are excluded. */
    suspend fun exportProducts(productIds: Set<Long>): String {
        require(productIds.isNotEmpty()) { "请先选择要导出的商品" }
        val rows = dao.observeStats().first()
        val selectedGroups = rows
            .map { it.product }
            .filter { it.id in productIds }
            .map { it.effectiveGroupId() }
            .toSet()
        val products = selectedGroups.mapNotNull { groupId ->
            val specs = dao.getGroupProducts(groupId)
            if (specs.isEmpty()) return@mapNotNull null
            val base = specs.first()
            ShareProduct(
                name = base.name,
                platform = Platform.fromStorage(base.platform),
                productUrl = base.productUrl.orEmpty(),
                tag = base.tag.normalizedTag(),
                groupId = groupId,
                specs = specs.map { spec ->
                    ShareSpec(
                        specName = spec.specName.ifBlank { Product.DEFAULT_SPEC_NAME },
                        merchant = spec.merchant.trim(),
                        quantity = spec.quantity,
                        specUuid = spec.specUuid,
                        records = dao.getRecords(spec.id).map { record ->
                            ShareRecord(
                                priceCents = record.priceCents,
                                recordedAt = record.recordedAt,
                                note = record.note,
                                source = PriceSource.fromStorage(record.source),
                                recordUuid = record.recordUuid
                            )
                        }
                    )
                }
            )
        }
        require(products.isNotEmpty()) { "没有找到可导出的商品" }
        return ShareCodec.encode(ShareBundle(products))
    }

    /** New codes use stable IDs. Older codes only have text and minute precision. */
    suspend fun importBundle(bundle: ShareBundle): ImportSummary = database.withTransaction {
        var newProducts = 0
        var mergedProducts = 0
        var newRecords = 0
        var skippedRecords = 0
        val now = System.currentTimeMillis()
        val usedGroups = mutableSetOf<String>()
        bundle.products.forEach { imported ->
            val groupId = imported.groupId.ifBlank {
                dao.legacyGroups(imported.name, imported.platform.storageKey, imported.productUrl)
                    .filterNot { it in usedGroups }
                    .firstOrNull { id ->
                        val candidates = dao.getGroupProducts(id)
                        imported.specs.any { spec -> candidates.any { it.matchesLegacy(spec) } }
                    } ?: UUID.randomUUID().toString()
            }
            usedGroups += groupId
            val existing = dao.getGroupProducts(groupId).toMutableList()
            val base = existing.firstOrNull()
            if (base == null) newProducts++ else mergedProducts++
            imported.specs.forEach { spec ->
                val existingSpec = existing.firstOrNull {
                    if (spec.specUuid.isNotBlank()) it.specUuid == spec.specUuid
                    else it.matchesLegacy(spec)
                }
                if (existingSpec != null) existing.remove(existingSpec)
                val productId = existingSpec?.id ?: dao.insertProduct(
                    ProductEntity(
                        name = base?.name ?: imported.name.trim().ifBlank { "未命名商品" },
                        imagePath = base?.imagePath,
                        platform = base?.platform ?: imported.platform.storageKey,
                        productUrl = base?.productUrl ?: imported.productUrl.trim().takeIf { it.isNotEmpty() },
                        createdAt = spec.records.minOfOrNull { it.recordedAt } ?: now,
                        updatedAt = now,
                        groupId = groupId,
                        specName = spec.specName.trim().ifBlank { Product.DEFAULT_SPEC_NAME },
                        quantity = spec.quantity,
                        specUuid = spec.specUuid.ifBlank { UUID.randomUUID().toString() },
                        merchant = spec.merchant.trim(),
                        tag = base?.tag ?: imported.tag.normalizedTag()
                    )
                )
                val legacyOccurrences = mutableMapOf<ShareRecord, Int>()
                spec.records.forEach { record ->
                    val note = record.note?.trim()?.take(60).orEmpty()
                    val source = record.source?.storageKey.orEmpty()
                    val duplicate = if (record.recordUuid.isNotBlank()) {
                        dao.hasRecord(record.recordUuid)
                    } else {
                        val occurrence = (legacyOccurrences[record] ?: 0) + 1
                        legacyOccurrences[record] = occurrence
                        dao.countLegacyRecords(productId, record.priceCents, record.recordedAt, note, source) >= occurrence
                    }
                    if (record.priceCents <= 0 || duplicate) {
                        skippedRecords++
                    } else {
                        dao.insertRecord(
                            PriceRecordEntity(
                                productId = productId,
                                priceCents = record.priceCents,
                                recordedAt = record.recordedAt.coerceAtMost(now),
                                note = note.ifEmpty { null },
                                source = source,
                                recordUuid = record.recordUuid.ifBlank { UUID.randomUUID().toString() },
                                createdAt = now
                            )
                        )
                        newRecords++
                    }
                }
            }
            dao.touchGroup(groupId, now)
        }
        ImportSummary(newProducts, mergedProducts, newRecords, skippedRecords)
    }
}

private fun ProductEntity.matchesLegacy(spec: ShareSpec): Boolean =
    specName.trim() == spec.specName.trim() && merchant.trim() == spec.merchant.trim() &&
        quantity == spec.quantity

private fun ProductStatsRow.toSpecSummary(): SpecSummary = SpecSummary(
    product = product.toDomain(),
    currentPriceCents = currentPriceCents,
    lowestPriceCents = lowestPriceCents,
    latestRecordedAt = latestRecordedAt,
    recordCount = recordCount
)

internal fun List<ProductStatsRow>.toProductSummary(): ProductSummary {
    val specs = map { it.toSpecSummary() }.sortedBy { it.product.id }
    val primary = specs.latestSpec()!!
    return ProductSummary(
        product = specs.first().product,
        currentPriceCents = primary.currentPriceCents,
        lowestPriceCents = primary.lowestPriceCents,
        latestRecordedAt = primary.latestRecordedAt,
        recordCount = specs.sumOf { it.recordCount },
        specs = specs
    )
}

private fun ProductEntity.effectiveGroupId(): String =
    groupId.ifBlank { "legacy-$id" }

private fun SortOption.comparator(): Comparator<ProductSummary> = when (this) {
    SortOption.RECENT -> compareByDescending<ProductSummary> {
        it.latestRecordedAt ?: it.product.updatedAt
    }.thenByDescending { it.product.id }

    SortOption.PRICE_ASC -> compareBy<ProductSummary> {
        it.currentPriceCents ?: Long.MAX_VALUE
    }.thenBy { it.product.name }

    SortOption.PRICE_DESC -> compareByDescending<ProductSummary> {
        it.currentPriceCents ?: Long.MIN_VALUE
    }.thenBy { it.product.name }

    SortOption.LOWEST_ASC -> compareBy<ProductSummary> {
        it.lowestPriceCents ?: Long.MAX_VALUE
    }.thenBy { it.product.name }
}

fun ProductEntity.toDomain(): Product = Product(
    id = id,
    name = name,
    imagePath = imagePath,
    platform = Platform.fromStorage(platform),
    productUrl = productUrl,
    createdAt = createdAt,
    updatedAt = updatedAt,
    groupId = effectiveGroupId(),
    specName = specName.ifBlank { Product.DEFAULT_SPEC_NAME },
    quantity = quantity.takeIf { it > 0.0 && it.isFinite() } ?: 1.0,
    merchant = merchant.trim(),
    tag = tag.normalizedTag()
)

fun PriceRecordEntity.toDomain(): PricePoint = PricePoint(
    id = id,
    priceCents = priceCents,
    recordedAt = recordedAt,
    note = note,
    source = PriceSource.fromStorage(source)
)
