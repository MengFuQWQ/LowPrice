package com.lowprice.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculationDao {

    @Query("SELECT * FROM calculation_history ORDER BY createdAt DESC, id DESC LIMIT 80")
    fun observeHistory(): Flow<List<CalculationEntity>>

    @Insert
    suspend fun insert(entry: CalculationEntity): Long

    @Query("DELETE FROM calculation_history WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM calculation_history")
    suspend fun clear()
}
