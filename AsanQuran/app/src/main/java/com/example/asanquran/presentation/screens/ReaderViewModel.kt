package com.example.asanquran.presentation.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asanquran.R
import com.example.asanquran.data.audio.AyahAudioPlayer
import com.example.asanquran.data.audio.AyahAudioRef
import com.example.asanquran.data.local.datastore.ParaCatalog
import com.example.asanquran.domain.model.AyahContent
import com.example.asanquran.domain.model.BookmarkEntity
import com.example.asanquran.domain.model.RecentSurahEntity
import com.example.asanquran.domain.model.RevelationType
import com.example.asanquran.domain.model.SurahSummary
import com.example.asanquran.domain.repository.BookmarkRepository
import com.example.asanquran.domain.repository.ReadingStatsRepository
import com.example.asanquran.domain.repository.RecentRepository
import kotlinx.coroutines.delay
import com.example.asanquran.domain.usecase.GetAyahsForJuzUseCase
import com.example.asanquran.domain.usecase.GetAyahsForSurahUseCase
import com.example.asanquran.domain.usecase.GetSurahListUseCase
import com.example.asanquran.presentation.utils.SettingsPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Reader — ayah text comes from the bundled Quran assets, bookmarks from Room, reader
 * preferences from SharedPreferences. Nothing is fetched.
 */
@HiltViewModel
class ReaderViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val getSurahList: GetSurahListUseCase,
    private val getAyahsForSurah: GetAyahsForSurahUseCase,
    private val getAyahsForJuz: GetAyahsForJuzUseCase,
    private val bookmarkRepository: BookmarkRepository,
    private val recentRepository: RecentRepository,
    private val readingStats: ReadingStatsRepository,
    private val audioPlayer: AyahAudioPlayer,
) : ViewModel() {

    private var sessionJob: Job? = null

    /**
     * Counts reading time while the reader is on screen. Written in fixed ticks so a crash
     * or a kill loses at most one tick, and so no wall-clock arithmetic is needed.
     */
    fun startSession() {
        if (sessionJob?.isActive == true) return
        sessionJob = viewModelScope.launch {
            while (true) {
                delay(SESSION_TICK_MS)
                readingStats.record(SESSION_TICK_SECONDS)
            }
        }
    }

    fun stopSession() {
        sessionJob?.cancel()
        sessionJob = null
    }

    private val _state = MutableStateFlow(
        ReaderUiState(
            showTranslation = SettingsPreferences.getShowTranslation(context),
            showTafsir = SettingsPreferences.getShowTafsir(context),
            reciter = SettingsPreferences.getReciter(context, DEFAULT_RECITER),
        ),
    )
    val state: StateFlow<ReaderUiState> = _state.asStateFlow()

    private var loadedKey = ""
    private var surah: SurahSummary? = null
    private var ayahContent: List<AyahContent> = emptyList()

    /** Rows currently in Room for this surah — kept so a toggle can delete the right one. */
    private var savedBookmarks: List<BookmarkEntity> = emptyList()
    private var bookmarkJob: Job? = null

    /**
     * Must stay below the properties above.
     *
     * `viewModelScope` runs on `Dispatchers.Main.immediate`, so this coroutine starts
     * synchronously inside the constructor when the ViewModel is built on the main thread,
     * and `audioPlayer.state` is a StateFlow that emits at once. Declared any earlier, the
     * collector would touch `_state` before it exists and throw during construction.
     */
    init {
        // The player owns playback truth; the screen just renders what it reports.
        viewModelScope.launch {
            audioPlayer.state.collect { audio ->
                _state.value = _state.value.copy(
                    playingAyah = audio.ayahNumber.takeIf { audio.playing || audio.buffering },
                    audioProgress = audio.progressPercent,
                    audioError = audio.error,
                )
            }
        }
    }

    /**
     * Opens a whole para. Uses [GetAyahsForJuzUseCase], which the app shipped but never
     * called until the para list existed.
     */
    fun loadJuz(juzNumber: Int) {
        val key = "juz-$juzNumber"
        if (key == loadedKey) return
        loadedKey = key

        viewModelScope.launch {
            val ayahs = withContext(Dispatchers.Default) { getAyahsForJuz(juzNumber) }
            if (ayahs.isEmpty()) return@launch

            surah = null
            ayahContent = ayahs
            val para = ParaCatalog.byNumber(juzNumber)
            val label = context.getString(R.string.atq_para_number, juzNumber)

            _state.value = _state.value.copy(
                surahName = label,
                surahNameArabic = para?.nameArabic.orEmpty(),
                surahCaption = "$juzNumber · ${ayahs.size} AYAHS",
                headerCaption = "$label  ·  ${ayahs.size} AYAHS",
                ayahs = ayahs.map { it.toRow() },
                prevSurah = "",
                nextSurah = "",
                surahBookmarked = false,
            )

            audioPlayer.setQueue(
                refs = ayahs.map { AyahAudioRef(it.ayahNumber, it.globalAyahNumber) },
                surahName = label,
            )
            recordRecent(
                surahId = ayahs.first().surahId,
                displayName = label,
                ayahNumber = ayahs.first().ayahNumber,
                displayType = "PARA",
            )
            bookmarkJob?.cancel()
        }
    }

    fun load(surahId: Int) {
        val key = "surah-$surahId"
        if (key == loadedKey) return
        loadedKey = key

        viewModelScope.launch {
            val loaded = withContext(Dispatchers.Default) {
                val surahs = getSurahList()
                val header = surahs.firstOrNull { it.id == surahId } ?: return@withContext null
                val content = getAyahsForSurah(surahId)
                val index = surahs.indexOfFirst { it.id == surahId }
                Loaded(
                    header = header,
                    content = content,
                    prev = surahs.getOrNull(index - 1)?.nameEnglish.orEmpty(),
                    next = surahs.getOrNull(index + 1)?.nameEnglish.orEmpty(),
                )
            } ?: return@launch

            surah = loaded.header
            ayahContent = loaded.content

            val revelation =
                if (loaded.header.revelationType == RevelationType.MAKKI) "Makki" else "Madani"

            _state.value = _state.value.copy(
                surahName = loaded.header.nameEnglish,
                surahNameArabic = loaded.header.nameArabic,
                surahCaption = "${loaded.header.id} · ${loaded.header.versesCount} AYAHS",
                headerCaption = "$revelation  ·  ${loaded.header.versesCount} AYAHS",
                ayahs = loaded.content.map { it.toRow() },
                prevSurah = loaded.prev,
                nextSurah = loaded.next,
            )

            audioPlayer.setQueue(
                refs = loaded.content.map { AyahAudioRef(it.ayahNumber, it.globalAyahNumber) },
                surahName = loaded.header.nameEnglish,
            )
            // Without this nothing ever wrote `recent_surah`, so Home's continue-reading
            // card could never change.
            recordRecent(
                surahId = loaded.header.id,
                displayName = loaded.header.nameEnglish,
                ayahNumber = 1,
                displayType = "SURAH",
            )
            observeBookmarks(surahId)
        }
    }

    private fun AyahContent.toRow() = AyahRow(
        number = ayahNumber,
        arabic = arabic,
        urdu = urduTranslation.ifBlank { null },
        note = tafsir.ifBlank { null },
    )

    private fun recordRecent(
        surahId: Int,
        displayName: String,
        ayahNumber: Int,
        displayType: String,
    ) {
        viewModelScope.launch {
            recentRepository.insert(
                RecentSurahEntity(
                    surahId = surahId,
                    surahName = displayName,
                    ayahNumber = ayahNumber,
                    displayName = displayName,
                    displayType = displayType,
                ),
            )
        }
    }

    /**
     * Room is the source of truth — the UI only ever renders what the table says.
     * A row with `ayahNo == 0` is the surah-level bookmark; anything else is an ayah.
     */
    private fun observeBookmarks(surahId: Int) {
        bookmarkJob?.cancel()
        bookmarkJob = viewModelScope.launch {
            bookmarkRepository.getBookmarksBySurah(surahId).collect { rows ->
                savedBookmarks = rows
                _state.value = _state.value.copy(
                    bookmarked = rows.filter { it.ayahNo > 0 }.map { it.ayahNo }.toSet(),
                    surahBookmarked = rows.any { it.ayahNo == SURAH_LEVEL },
                )
            }
        }
    }

    fun onIntent(intent: ReaderIntent) {
        when (intent) {
            is ReaderIntent.BookmarkAyah -> toggleBookmark(intent.number)
            ReaderIntent.BookmarkSurah -> toggleSurahBookmark()

            is ReaderIntent.TranslationChanged -> {
                persistReader(showTranslation = intent.value, showTafsir = _state.value.showTafsir)
                _state.value = _state.value.copy(showTranslation = intent.value)
            }

            is ReaderIntent.TafsirChanged -> {
                persistReader(
                    showTranslation = _state.value.showTranslation,
                    showTafsir = intent.value,
                )
                _state.value = _state.value.copy(showTafsir = intent.value)
            }

            else -> _state.value = reduce(_state.value, intent)
        }
    }

    private fun reduce(s: ReaderUiState, intent: ReaderIntent): ReaderUiState = when (intent) {
        ReaderIntent.OpenSettings -> s.copy(settingsOpen = true)
        ReaderIntent.CloseSettings -> s.copy(settingsOpen = false)

        // Audio commands go to the player; its Flow brings the new state back.
        ReaderIntent.StopAudio -> s.also { audioPlayer.stop() }
        ReaderIntent.ToggleAudio -> s.also {
            if (s.playingAyah != null) audioPlayer.pause() else audioPlayer.resume()
        }

        is ReaderIntent.PlayAyah -> s.also { audioPlayer.toggle(intent.number) }
        ReaderIntent.NextAyah -> s.also { audioPlayer.next() }
        ReaderIntent.PrevAyah -> s.also { audioPlayer.previous() }
        ReaderIntent.AudioErrorShown -> s.also { audioPlayer.clearError() }

        is ReaderIntent.FontScaleChanged -> s.copy(fontScalePercent = intent.percent)
        is ReaderIntent.NightModeChanged -> s.copy(nightMode = intent.value)
        else -> s
    }

    /**
     * Playback deliberately outlives this ViewModel — the whole point of the background
     * service is that closing the reader does not stop the recitation. The user stops it
     * from the audio bar or the notification.
     */
    override fun onCleared() {
        stopSession()
        super.onCleared()
    }

    /**
     * Toggle writes to Room and returns; the state update arrives through the Flow in
     * [observeBookmarks], so the list and the icon can never disagree.
     */
    private fun toggleBookmark(ayahNumber: Int) {
        val header = surah ?: return
        viewModelScope.launch {
            val existing = savedBookmarks.firstOrNull { it.ayahNo == ayahNumber }
            if (existing != null) {
                bookmarkRepository.delete(existing)
                return@launch
            }

            val ayah = ayahContent.firstOrNull { it.ayahNumber == ayahNumber } ?: return@launch
            bookmarkRepository.insert(
                BookmarkEntity(
                    surahNo = header.id,
                    ayahNo = ayahNumber,
                    juzNo = ayah.juzNumber,
                    surahName = header.nameEnglish,
                    surahRef = "${header.id}:$ayahNumber",
                    category = "Surah",
                    type = "BOOKMARK",
                    arabic = ayah.arabic,
                    translation = ayah.urduTranslation,
                ),
            )
        }
    }

    /**
     * The surah-level bookmark is stored as one row with `ayahNo = 0`, carrying the surah's
     * Arabic name instead of ayah text — so the bookmarks list can render it without
     * pretending it is a verse.
     */
    private fun toggleSurahBookmark() {
        val header = surah ?: return
        viewModelScope.launch {
            val existing = savedBookmarks.firstOrNull { it.ayahNo == SURAH_LEVEL }
            if (existing != null) {
                bookmarkRepository.delete(existing)
                return@launch
            }
            bookmarkRepository.insert(
                BookmarkEntity(
                    surahNo = header.id,
                    ayahNo = SURAH_LEVEL,
                    juzNo = header.paraStart,
                    surahName = header.nameEnglish,
                    surahRef = header.id.toString(),
                    category = "Surah",
                    type = "SURAH",
                    arabic = header.nameArabic,
                    translation = "",
                ),
            )
        }
    }

    private fun persistReader(showTranslation: Boolean, showTafsir: Boolean) {
        SettingsPreferences.saveReaderSettings(
            context = context,
            readingMode = SettingsPreferences.getReadingMode(context),
            showWordByWord = SettingsPreferences.getShowWordByWord(context),
            showTranslation = showTranslation,
            showTafsir = showTafsir,
            showRukuInfo = SettingsPreferences.getShowRukuInfo(context),
        )
    }

    private data class Loaded(
        val header: SurahSummary,
        val content: List<AyahContent>,
        val prev: String,
        val next: String,
    )

    private companion object {
        const val DEFAULT_RECITER = "شیخ مشاری راشد العفاسی"

        /** Sentinel ayah number marking a surah-level bookmark. */
        const val SURAH_LEVEL = 0

        const val SESSION_TICK_MS = 30_000L
        const val SESSION_TICK_SECONDS = 30L
    }
}
