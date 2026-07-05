package com.mindtrace.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface AppUsageDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(usageList: List<AppUsageEntity>)

    @Query("SELECT * FROM app_usage WHERE date = :date ORDER BY usageTimeMillis DESC")
    suspend fun getUsageForDate(date: String): List<AppUsageEntity>

    @Query("SELECT * FROM app_usage WHERE date = :date ORDER BY usageTimeMillis DESC LIMIT 5")
    suspend fun getTopAppsForDate(date: String): List<AppUsageEntity>

    @Query("SELECT SUM(usageTimeMillis) FROM app_usage WHERE date = :date")
    suspend fun getTotalUsageForDate(date: String): Long?

    @Query("SELECT * FROM app_usage WHERE date BETWEEN :startDate AND :endDate ORDER BY date ASC")
    suspend fun getUsageForRange(startDate: String, endDate: String): List<AppUsageEntity>

    @Query("DELETE FROM app_usage WHERE date = :date")
    suspend fun deleteForDate(date: String)

    @Query("DELETE FROM app_usage WHERE date < :cutoffDate")
    suspend fun deleteOlderThan(cutoffDate: String)
}
