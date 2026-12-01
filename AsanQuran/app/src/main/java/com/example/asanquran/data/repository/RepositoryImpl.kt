package com.example.asanquran.data.repository

import com.example.asanquran.data.local.datastore.LocalQuranDataSource
import com.example.asanquran.data.local.datastore.PreferencesDataSource
import com.example.asanquran.domain.model.AppLanguage
import com.example.asanquran.domain.model.AyahContent
import com.example.asanquran.domain.model.ReadingProgress
import com.example.asanquran.domain.model.SearchScope
import com.example.asanquran.domain.model.SurahSummary
import com.example.asanquran.domain.repository.QuranRepository
import com.example.asanquran.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val preferencesDataSource: PreferencesDataSource
) : SettingsRepository {

    override suspend fun setLanguage(language: AppLanguage) {
        preferencesDataSource.setLanguage(language)
    }
}

@Singleton
class QuranRepositoryImpl @Inject constructor(
    private val localQuranDataSource: LocalQuranDataSource
) : QuranRepository {

    override fun getSurahList(): List<SurahSummary> = localQuranDataSource.getAllSurahs()

    override fun getRecentSurahs(): Flow<List<SurahSummary>> = localQuranDataSource.getRecentSurahs()

    override fun getAyahsForSurah(surahId: Int): List<AyahContent> =
        localQuranDataSource.getAyahsForSurah(surahId)

    override fun getReadingProgress(): Flow<ReadingProgress> = localQuranDataSource.getReadingProgress()

    override fun getAyahsForJuz(juzNumber: Int): List<AyahContent> =
        localQuranDataSource.getAyahsForJuz(juzNumber)

    override fun searchAyahs(query: String, scope: SearchScope, limit: Int): List<AyahContent> =
        localQuranDataSource.search(query, scope, limit)

    override fun ayahAt(surahId: Int, ayahNumber: Int): AyahContent? =
        localQuranDataSource.ayahAt(surahId, ayahNumber)
}
