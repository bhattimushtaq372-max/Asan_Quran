package com.example.asanquran.domain.dao

import androidx.room.Dao
import androidx.room.Query
import com.example.asanquran.domain.model.ReadingDayEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReadingDayDao {

    /**
     * Adds to today's total, creating the row on first read of the day. Done in SQL rather
     * than read-modify-write so two reader sessions cannot clobber each other.
     */
    @Query(
        """
        INSERT INTO reading_day (date, seconds) VALUES (:date, :seconds)
        ON CONFLICT(date) DO UPDATE SET seconds = seconds + :seconds
        """,
    )
    suspend fun addSeconds(date: String, seconds: Long)

    /** Newest first — the streak walks backwards from today. */
    @Query("SELECT * FROM reading_day ORDER BY date DESC")
    fun observeDays(): Flow<List<ReadingDayEntity>>

    @Query("SELECT COALESCE(SUM(seconds), 0) FROM reading_day WHERE date >= :fromDate")
    fun observeSecondsSince(fromDate: String): Flow<Long>

    @Query("DELETE FROM reading_day")
    suspend fun clear()
}
