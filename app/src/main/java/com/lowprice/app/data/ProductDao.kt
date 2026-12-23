package com.lowprice.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {

    @Query(
        """
        SELECT p.*,
            (SELECT r.priceCents FROM price_records r
                WHERE r.productId = p.id
                ORDER BY r.recordedAt DESC, r.id DESC LIMIT 1) AS currentPriceCents,
            (SELECT MIN(r.priceCents) FROM price_records r
                WHERE r.productId = p.id) AS lowestPriceCents,
            (SELECT r.recordedAt FROM price_records r
                WHERE r.productId = p.id
                ORDER BY r.recordedAt DESC, r.id DESC LIMIT 1) AS latestRecordedAt,
            (SELECT COUNT(*) FROM price_records r
                WHERE r.productId = p.id) AS recordCount
        FROM products p
        """
    )
    fun observeStats(): Flow<List<ProductStatsRow>>

    @Query(
        """
        SELECT p.*,
            (SELECT r.priceCents FROM price_records r
                WHERE r.productId = p.id
                ORDER BY r.recordedAt DESC, r.id DESC LIMIT 1) AS currentPriceCents,
            (SELECT MIN(r.priceCents) FROM price_records r
                WHERE r.productId = p.id) AS lowestPriceCents,
            (SELECT r.recordedAt FROM price_records r
                WHERE r.productId = p.id
                ORDER BY r.recordedAt DESC, r.id DESC LIMIT 1) AS latestRecordedAt,
            (SELECT COUNT(*) FROM price_records r
                WHERE r.productId = p.id) AS recordCount
        FROM products p
        WHERE p.groupId = :groupId
        ORDER BY p.id ASC
        """
    )
    fun observeGroupStats(groupId: String): Flow<List<ProductStatsRow>>

    @Query("SELECT * FROM products WHERE groupId = :groupId ORDER BY id ASC")
    suspend fun getGroupProducts(groupId: String): List<ProductEntity>

    @Query("SELECT DISTINCT tag FROM products WHERE tag != '' ORDER BY tag")
    fun observeProductTags(): Flow<List<String>>

    @Query("""
        SELECT DISTINCT groupId FROM products
        WHERE TRIM(name) = TRIM(:name) AND platform = :platform
          AND TRIM(IFNULL(productUrl, '')) = TRIM(:url) AND groupId != ''
    """)
    suspend fun legacyGroups(name: String, platform: String, url: String): List<String>

    @Query("SELECT EXISTS(SELECT 1 FROM price_records WHERE recordUuid = :uuid)")
    suspend fun hasRecord(uuid: String): Boolean

    @Query("""
        SELECT COUNT(*) FROM price_records
        WHERE productId = :productId AND priceCents = :priceCents
          AND recordedAt / 60000 = :recordedAt / 60000
          AND IFNULL(note, '') = :note AND source = :source
    """)
    suspend fun countLegacyRecords(
        productId: Long, priceCents: Long, recordedAt: Long, note: String, source: String
    ): Int

    @Query("DELETE FROM products WHERE groupId = :groupId")
    suspend fun deleteGroup(groupId: String)

    @Query("SELECT * FROM products WHERE id = :productId")
    fun observeProduct(productId: Long): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE id = :productId")
    suspend fun getProduct(productId: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertProduct(product: ProductEntity): Long

    @Query("UPDATE products SET updatedAt = :timestamp WHERE id = :productId")
    suspend fun touchProduct(productId: Long, timestamp: Long)

    @Query("UPDATE products SET updatedAt = :timestamp WHERE groupId = :groupId")
    suspend fun touchGroup(groupId: String, timestamp: Long)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProduct(productId: Long)

    @Query("UPDATE products SET imagePath = :path, updatedAt = :timestamp WHERE groupId = :groupId")
    suspend fun updateGroupImage(groupId: String, path: String?, timestamp: Long)

    @Query("UPDATE products SET tag = :tag, updatedAt = :timestamp WHERE groupId = :groupId")
    suspend fun updateGroupTag(groupId: String, tag: String, timestamp: Long)

    @Query(
        """
        UPDATE price_records
        SET priceCents = :priceCents, recordedAt = :recordedAt, note = :note, source = :source
        WHERE id = :recordId
        """
    )
    suspend fun updateRecord(
        recordId: Long,
        priceCents: Long,
        recordedAt: Long,
        note: String?,
        source: String
    )

    @Query("SELECT * FROM price_records WHERE id = :recordId")
    suspend fun getRecord(recordId: Long): PriceRecordEntity?

    @Query(
        """
        SELECT * FROM price_records
        WHERE productId = :productId
        ORDER BY recordedAt DESC, id DESC
        """
    )
    fun observeRecords(productId: Long): Flow<List<PriceRecordEntity>>

    @Query(
        """
        SELECT * FROM price_records
        WHERE productId = :productId
        ORDER BY recordedAt ASC, id ASC
        """
    )
    suspend fun getRecords(productId: Long): List<PriceRecordEntity>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRecord(record: PriceRecordEntity): Long

    @Query("DELETE FROM price_records WHERE id = :recordId")
    suspend fun deleteRecord(recordId: Long)

    @Query(
        """
        SELECT (SELECT COUNT(DISTINCT groupId) FROM products) AS productCount,
               (SELECT COUNT(*) FROM price_records) AS recordCount
        """
    )
    fun observeTotals(): Flow<LibraryTotals>

    @Query("DELETE FROM pk_entries WHERE productId IN (SELECT id FROM products WHERE groupId = :groupId)")
    suspend fun deletePkEntriesForGroup(groupId: String)
}

data class LibraryTotals(
    val productCount: Int,
    val recordCount: Int
)
