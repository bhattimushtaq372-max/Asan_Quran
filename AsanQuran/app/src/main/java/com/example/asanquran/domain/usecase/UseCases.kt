package com.example.asanquran.domain.usecase

import com.example.asanquran.domain.model.AppLanguage
import com.example.asanquran.domain.model.AyahContent
import com.example.asanquran.domain.model.ReadingProgress
import com.example.asanquran.domain.model.SearchScope
import com.example.asanquran.domain.model.SurahSummary
import com.example.asanquran.domain.repository.QuranRepository
import com.example.asanquran.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class SaveLanguageUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(language: AppLanguage) {
        settingsRepository.setLanguage(language)
    }
}

class GetSurahListUseCase @Inject constructor(
    private val quranRepository: QuranRepository
) {
    operator fun invoke(): List<SurahSummary> = quranRepository.getSurahList()
}

class GetRecentSurahsUseCase @Inject constructor(
    private val quranRepository: QuranRepository
) {
    operator fun invoke(): Flow<List<SurahSummary>> = quranRepository.getRecentSurahs()
}

class GetAyahsForSurahUseCase @Inject constructor(
    private val quranRepository: QuranRepository
) {
    operator fun invoke(surahId: Int): List<AyahContent> = quranRepository.getAyahsForSurah(surahId)
}

class SearchAyahsUseCase @Inject constructor(
    private val quranRepository: QuranRepository
) {
    operator fun invoke(query: String, scope: SearchScope, limit: Int): List<AyahContent> =
        quranRepository.searchAyahs(query, scope, limit)
}

class GetAyahByReferenceUseCase @Inject constructor(
    private val quranRepository: QuranRepository
) {
    operator fun invoke(surahId: Int, ayahNumber: Int): AyahContent? =
        quranRepository.ayahAt(surahId, ayahNumber)
}

class GetReadingProgressUseCase @Inject constructor(
    private val quranRepository: QuranRepository
) {
    operator fun invoke(): Flow<ReadingProgress> = quranRepository.getReadingProgress()
}

class GetAyahsForJuzUseCase @Inject constructor(
    private val quranRepository: QuranRepository
) {
    operator fun invoke(juzNumber: Int): List<AyahContent> = quranRepository.getAyahsForJuz(juzNumber)
}

