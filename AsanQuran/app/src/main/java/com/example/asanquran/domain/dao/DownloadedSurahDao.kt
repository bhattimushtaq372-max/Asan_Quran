package com.example.asanquran.domain.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.asanquran.domain.model.DownloadedSurahEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadedSurahDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(row: DownloadedSurahEntity)

    @Query("SELECT * FROM downloaded_surah WHERE reciterKey = :reciterKey ORDER BY surahId")
    fun observeForReciter(reciterKey: String): Flow<List<DownloadedSurahEntity>>

    @Query("SELECT * FROM downloaded_surah")
    fun observeAll(): Flow<List<DownloadedSurahEntity>>

    @Query("SELECT surahId FROM downloaded_surah WHERE reciterKey = :reciterKey")
    suspend fun idsForReciter(reciterKey: String): List<Int>

    @Query("DELETE FROM downloaded_surah WHERE surahId = :surahId AND reciterKey = :reciterKey")
    suspend fun delete(surahId: Int, reciterKey: String)

    @Query("DELETE FROM downloaded_surah WHERE reciterKey = :reciterKey")
    suspend fun deleteAllForReciter(reciterKey: String)

    @Query("SELECT COALESCE(SUM(bytes), 0) FROM downloaded_surah")
    fun observeTotalBytes(): Flow<Long>
}
