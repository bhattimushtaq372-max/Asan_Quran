package com.example.asanquran.domain.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.asanquran.domain.model.RecentSurahEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecentSurahDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: RecentSurahEntity)

    @Query(
        """
        SELECT *
        FROM recent_surah
        ORDER BY openedAt DESC
        LIMIT 10
    """
    )
    fun getRecentSurahs(): Flow<List<RecentSurahEntity>>

    @Query("SELECT * FROM recent_surah ORDER BY openedAt DESC")
    suspend fun getRecentSurahsSnapshot(): List<RecentSurahEntity>

    @Query("DELETE FROM recent_surah WHERE surahId = :surahId")
    suspend fun deleteRecentSurah(surahId: Int)

    // NAYI QUERY:
    @Query(
        """
        SELECT *
        FROM recent_surah
        ORDER BY openedAt DESC
        LIMIT 1
    """
    )
    fun getLastOpenedSurah(): Flow<RecentSurahEntity?>

    @Query("DELETE FROM recent_surah")
    suspend fun deleteAllRecentSurahs()
}
