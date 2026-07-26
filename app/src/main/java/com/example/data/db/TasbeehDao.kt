package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TasbeehDao {
    @Query("SELECT * FROM tasbeeh_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<TasbeehEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: TasbeehEntity)

    @Query("DELETE FROM tasbeeh_logs")
    suspend fun clearAll()
}
