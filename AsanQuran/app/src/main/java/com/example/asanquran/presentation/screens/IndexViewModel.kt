package com.example.asanquran.presentation.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asanquran.R
import com.example.asanquran.data.local.datastore.ParaCatalog
import com.example.asanquran.domain.model.BookmarkEntity
import com.example.asanquran.domain.model.RevelationType
import com.example.asanquran.domain.model.SurahSummary
import com.example.asanquran.domain.repository.AudioDownloadRepository
import com.example.asanquran.domain.repository.BookmarkRepository
import com.example.asanquran.domain.usecase.GetSurahListUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Surah index and the bookmarks tab.
 *
 * Surah rows are filtered in memory over the bundled catalogue; bookmark rows come from
 * Room and are re-filtered whenever the table, the query or the chip changes. No network.
 */
@HiltViewModel
class IndexViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val getSurahList: GetSurahListUseCase,
    private val bookmarkRepository: BookmarkRepository,
    private val downloads: AudioDownloadRepository,
) : ViewModel() {

    private var all: List<SurahSummary> = emptyList()
    private var savedBookmarks: List<BookmarkEntity> = emptyList()

    /** Surahs whose recitation is on disk for the current reciter. */
    private var downloadedIds: Set<Int> = emptySet()

    private val _state = MutableStateFlow(IndexUiState())
    val state: StateFlow<IndexUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            all = withContext(Dispatchers.Default) { getSurahList() }
            applyFilters()
        }
        viewModelScope.launch {
            bookmarkRepository.getBookmarks().collect { rows ->
                savedBookmarks = rows
                applyFilters()
            }
        }
        // Keeps the "Downloaded" chip honest as downloads finish or are deleted.
        viewModelScope.launch {
            downloads.observeDownloaded(downloads.currentReciter().editionKey).collect { rows ->
                downloadedIds = rows.map { it.surahId }.toSet()
                applyFilters()
            }
        }
    }

    fun onIntent(intent: IndexIntent) {
        when (intent) {
            is IndexIntent.QueryChanged -> {
                _state.value = _state.value.copy(query = intent.value)
                applyFilters()
            }

            is IndexIntent.FilterSelected -> {
                _state.value = _state.value.copy(selectedFilter = intent.index)
                applyFilters()
            }

            is IndexIntent.TabSelected -> {
                // Tabs carry different chip sets, so the chip selection resets with the tab.
                _state.value = _state.value.copy(selectedTab = intent.index, selectedFilter = 0)
                applyFilters()
            }

            is IndexIntent.DeleteBookmark -> viewModelScope.launch {
                bookmarkRepository.delete(intent.id)
            }

            is IndexIntent.EditBookmarkNote -> {
                val row = savedBookmarks.firstOrNull { it.id == intent.id } ?: return
                _state.value = _state.value.copy(
                    noteEditor = NoteEditor(bookmarkId = intent.id, text = row.note),
                )
            }

            is IndexIntent.NoteTextChanged -> {
                val editor = _state.value.noteEditor ?: return
                _state.value = _state.value.copy(noteEditor = editor.copy(text = intent.value))
            }

            IndexIntent.SaveNote -> saveNote()
            IndexIntent.DismissNote -> _state.value = _state.value.copy(noteEditor = null)

            // Opening and sharing are owned by the shell.
            is IndexIntent.OpenSurah,
            is IndexIntent.OpenPara,
            is IndexIntent.ShareBookmark,
            -> Unit
        }
    }

    /**
     * Writes the note onto the existing row. The list refresh arrives through the Room
     * Flow, so the card and the table can never drift apart.
     */
    private fun saveNote() {
        val editor = _state.value.noteEditor ?: return
        val row = savedBookmarks.firstOrNull { it.id == editor.bookmarkId }
        _state.value = _state.value.copy(noteEditor = null)
        if (row == null) return
        viewModelScope.launch {
            bookmarkRepository.update(row.copy(note = editor.text.trim()))
        }
    }

    private fun applyFilters() {
        val s = _state.value
        _state.value = when {
            s.onBookmarksTab -> s.copy(bookmarks = filterBookmarks(s))
            s.onParaTab -> s.copy(paras = filterParas(s))
            else -> s.copy(rows = filterSurahs(s))
        }
    }

    /** The thirty ajza, labelled with the surah and ayah each one opens at. */
    private fun filterParas(s: IndexUiState): List<ParaRow> {
        val query = s.query.trim()
        return ParaCatalog.all
            .filter { para ->
                query.isEmpty() ||
                    para.number.toString() == query ||
                    para.nameArabic.contains(query)
            }
            .map { para ->
                val surah = all.firstOrNull { it.id == para.startSurah }
                ParaRow(
                    number = para.number,
                    nameArabic = para.nameArabic,
                    startLabel = context.getString(
                        R.string.atq_para_starts,
                        surah?.nameEnglish.orEmpty(),
                        para.startAyah,
                    ),
                )
            }
    }

    private fun filterSurahs(s: IndexUiState): List<SurahRow> {
        val query = s.query.trim()
        return all
            .asSequence()
            .filter { surah ->
                when (s.selectedFilter) {
                    FILTER_MAKKI -> surah.revelationType == RevelationType.MAKKI
                    FILTER_MADANI -> surah.revelationType == RevelationType.MADANI
                    // The text always ships in the APK; what can be missing is the
                    // recitation, so this chip means "audio is on the device".
                    FILTER_DOWNLOADED -> surah.id in downloadedIds
                    else -> true
                }
            }
            .filter { surah ->
                query.isEmpty() ||
                    surah.nameEnglish.contains(query, ignoreCase = true) ||
                    surah.nameUrdu.contains(query) ||
                    surah.nameArabic.contains(query) ||
                    surah.id.toString() == query
            }
            .map { surah ->
                SurahRow(
                    number = surah.id,
                    name = surah.nameEnglish,
                    nameArabic = surah.nameArabic,
                    meaning = surah.nameUrdu,
                    ayahCount = surah.versesCount,
                    revelation = if (surah.revelationType == RevelationType.MAKKI) {
                        "Makki"
                    } else {
                        "Madani"
                    },
                )
            }
            .toList()
    }

    private fun filterBookmarks(s: IndexUiState): List<BookmarkRow> {
        val query = s.query.trim()
        return savedBookmarks
            .asSequence()
            .filter { row ->
                // ayahNo == 0 marks a surah-level bookmark; anything else is a saved ayah.
                when (s.selectedFilter) {
                    BOOKMARK_FILTER_AYAHS -> row.ayahNo > 0
                    BOOKMARK_FILTER_SURAHS -> row.ayahNo == 0
                    BOOKMARK_FILTER_NOTES -> row.note.isNotBlank()
                    else -> true
                }
            }
            .filter { row ->
                query.isEmpty() ||
                    row.arabic.contains(query) ||
                    row.translation.contains(query) ||
                    row.surahName.contains(query, ignoreCase = true) ||
                    row.surahRef.contains(query) ||
                    row.note.contains(query)
            }
            .map { row ->
                BookmarkRow(
                    id = row.id,
                    surahNo = row.surahNo,
                    reference = row.surahRef,
                    surahName = row.surahName,
                    arabic = row.arabic,
                    translation = row.translation,
                    note = row.note.ifBlank { null },
                )
            }
            .toList()
    }

    private companion object {
        const val FILTER_MAKKI = 1
        const val FILTER_MADANI = 2
        const val FILTER_DOWNLOADED = 3
        const val BOOKMARK_FILTER_AYAHS = 1
        const val BOOKMARK_FILTER_SURAHS = 2
        const val BOOKMARK_FILTER_NOTES = 3
    }
}
