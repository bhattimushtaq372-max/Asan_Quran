package com.example.asanquran.domain.dao

import androidx.room.*
import com.example.asanquran.domain.model.BookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    fun getBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
    suspend fun getBookmarksSnapshot(): List<BookmarkEntity>

    @Query("SELECT * FROM bookmarks WHERE surahNo=:surah")
    fun getBookmarksBySurah(surah: Int): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE juzNo=:juz")
    fun getBookmarksByJuz(juz: Int): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE (type='BOOKMARK' OR category='Surah') ORDER BY createdAt DESC")
    fun getSurahBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE juzNo > 0 ORDER BY juzNo ASC, createdAt DESC")
    fun getJuzBookmarks(): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks WHERE note!='' ORDER BY createdAt DESC")
    fun getBookmarksWithNotes(): Flow<List<BookmarkEntity>>

    @Query(
        """
        SELECT * FROM bookmarks
        WHERE arabic LIKE '%' || :query || '%'
            OR translation LIKE '%' || :query || '%'
            OR surahName LIKE '%' || :query || '%'
            OR surahRef LIKE '%' || :query || '%'
            OR category LIKE '%' || :query || '%'
            OR type LIKE '%' || :query || '%'
            OR note LIKE '%' || :query || '%'
        ORDER BY createdAt DESC
        """
    )
    fun searchBookmarks(query: String): Flow<List<BookmarkEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity)

    @Update
    suspend fun update(bookmark: BookmarkEntity)

    @Delete
    suspend fun delete(bookmark: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE id=:id")
    suspend fun delete(id: Int)

    @Query("DELETE FROM bookmarks")
    suspend fun deleteAllBookmarks()
}
