package com.lowprice.app.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "shopping_memos")
data class ShoppingMemo(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String
)

@Dao
interface CartDao {
    @Query("SELECT * FROM shopping_memos ORDER BY id DESC")
    fun observe(): Flow<List<ShoppingMemo>>

    @Query("SELECT COUNT(*) FROM shopping_memos")
    fun observeCount(): Flow<Int>

    @Insert
    suspend fun insert(memo: ShoppingMemo)

    @Query("UPDATE shopping_memos SET text = :text WHERE id = :id")
    suspend fun edit(id: Long, text: String)

    @Query("DELETE FROM shopping_memos WHERE id = :id")
    suspend fun complete(id: Long)
}
