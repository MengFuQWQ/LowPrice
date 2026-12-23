package com.lowprice.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ProductEntity::class,
        PriceRecordEntity::class,
        PkEntryEntity::class,
        ShoppingMemo::class,
        CalculationEntity::class
    ],
    version = 7,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun cartDao(): CartDao
    abstract fun productDao(): ProductDao
    abstract fun calculationDao(): CalculationDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE products ADD COLUMN groupId TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    "ALTER TABLE products ADD COLUMN specName TEXT NOT NULL DEFAULT '默认规格'"
                )
                db.execSQL(
                    "ALTER TABLE products ADD COLUMN quantity REAL NOT NULL DEFAULT 1"
                )
                db.execSQL(
                    "UPDATE products SET groupId = 'legacy-' || id WHERE groupId = ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS pk_entries (
                        productId INTEGER NOT NULL,
                        addedAt INTEGER NOT NULL,
                        PRIMARY KEY(productId)
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE price_records ADD COLUMN source TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE products ADD COLUMN merchant TEXT NOT NULL DEFAULT ''"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS calculation_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        mode TEXT NOT NULL,
                        expression TEXT NOT NULL,
                        result TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE products ADD COLUMN tag TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN specUuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE price_records ADD COLUMN recordUuid TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE products SET specUuid = lower(hex(randomblob(16)))")
                db.execSQL("UPDATE price_records SET recordUuid = lower(hex(randomblob(16)))")
                // Legacy IDs were local row numbers and can collide across devices.
                db.execSQL("UPDATE products SET groupId = specUuid WHERE groupId LIKE 'legacy-%' OR groupId = ''")
                db.execSQL("CREATE INDEX index_products_groupId ON products(groupId)")
                db.execSQL("CREATE UNIQUE INDEX index_products_specUuid ON products(specUuid)")
                db.execSQL("CREATE UNIQUE INDEX index_price_records_recordUuid ON price_records(recordUuid)")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE shopping_memos (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, text TEXT NOT NULL)")
            }
        }

        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "low_price.db"
            ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build()
    }
}
