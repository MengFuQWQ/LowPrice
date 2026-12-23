package com.lowprice.app.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(
    tableName = "products",
    indices = [Index("updatedAt"), Index("platform"), Index("groupId"), Index("specUuid", unique = true)]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val imagePath: String?,
    val platform: String,
    val productUrl: String?,
    val createdAt: Long,
    val updatedAt: Long,
    @ColumnInfo(defaultValue = "''") val groupId: String = "",
    @ColumnInfo(defaultValue = "'默认规格'") val specName: String = "默认规格",
    @ColumnInfo(defaultValue = "''") val merchant: String = "",
    @ColumnInfo(defaultValue = "''") val tag: String = "",
    @ColumnInfo(defaultValue = "1") val quantity: Double = 1.0,
    @ColumnInfo(defaultValue = "''") val specUuid: String = UUID.randomUUID().toString()
)

@Entity(tableName = "calculation_history")
data class CalculationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val expression: String,
    val result: String,
    val createdAt: Long
)

@Entity(tableName = "pk_entries")
data class PkEntryEntity(
    @PrimaryKey val productId: Long,
    val addedAt: Long
)

@Entity(
    tableName = "price_records",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("productId"), Index(value = ["productId", "recordedAt"]), Index("recordUuid", unique = true)]
)
data class PriceRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val productId: Long,
    val priceCents: Long,
    val recordedAt: Long,
    val note: String?,
    @ColumnInfo(defaultValue = "''") val source: String = "",
    val createdAt: Long,
    @ColumnInfo(defaultValue = "''") val recordUuid: String = UUID.randomUUID().toString()
)

/**
 * One row per product plus its derived price facts. Keeping the aggregate in SQL
 * guarantees that the low always covers every record, including after deletion.
 */
data class ProductStatsRow(
    @Embedded val product: ProductEntity,
    val currentPriceCents: Long?,
    val lowestPriceCents: Long?,
    val latestRecordedAt: Long?,
    val recordCount: Int
)
