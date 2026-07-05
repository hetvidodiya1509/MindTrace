package com.mindtrace.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface MoodEntryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: MoodEntry)

    @Query("SELECT * FROM mood_entries WHERE date = :date ORDER BY timestamp ASC")
    suspend fun getEntriesForDate(date: String): List<MoodEntry>

    @Query("SELECT * FROM mood_entries WHERE date BETWEEN :start AND :end ORDER BY timestamp ASC")
    suspend fun getEntriesForRange(start: String, end: String): List<MoodEntry>

    @Query("SELECT AVG(moodScore) FROM mood_entries WHERE date = :date")
    suspend fun getAverageMoodForDate(date: String): Float?

    @Query("SELECT COUNT(*) FROM mood_entries WHERE date = :date")
    suspend fun getCountForDate(date: String): Int

    @Query("DELETE FROM mood_entries WHERE date < :cutoff")
    suspend fun deleteOlderThan(cutoff: String)
}
