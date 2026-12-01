package com.example.asanquran.domain.repository

import com.example.asanquran.domain.dao.RecentSurahDao
import com.example.asanquran.domain.model.RecentSurahEntity
import jakarta.inject.Inject

class RecentRepository @Inject constructor(
    private val dao: RecentSurahDao
) {

    suspend fun insert(item: RecentSurahEntity) {
        dao.insert(item)
    }

    fun getRecent() = dao.getRecentSurahs()

    suspend fun deleteRecentSurah(surahId: Int) {
        dao.deleteRecentSurah(surahId)
    }
}
