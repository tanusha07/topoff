package com.tanusha.topoff.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** The SQL. Room writes the boring code behind these functions for us. */
@Dao
interface FillUpDao {

    @Query("SELECT * FROM fill_ups ORDER BY odometerMiles DESC")
    fun observeAll(): Flow<List<FillUpEntity>>

    @Insert
    suspend fun insert(fillUp: FillUpEntity): Long

    @Insert
    suspend fun insertAll(fillUps: List<FillUpEntity>)

    @Update
    suspend fun update(fillUp: FillUpEntity)

    @Delete
    suspend fun delete(fillUp: FillUpEntity)

    @Query("DELETE FROM fill_ups")
    suspend fun deleteAll()
}
