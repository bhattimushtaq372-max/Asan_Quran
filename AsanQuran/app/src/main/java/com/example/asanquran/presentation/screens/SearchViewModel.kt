package com.example.asanquran.presentation.screens

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.asanquran.R
import com.example.asanquran.domain.model.AyahContent
import com.example.asanquran.domain.model.SearchScope
import com.example.asanquran.domain.model.SurahSummary
import com.example.asanquran.domain.usecase.GetAyahByReferenceUseCase
import com.example.asanquran.domain.usecase.GetSurahListUseCase
import com.example.asanquran.domain.usecase.SearchAyahsUseCase
import com.example.asanquran.presentation.utils.SettingsPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Search — `ui_kits/reader_app/SearchScreen.jsx`.
 *
 * Everything is read out of the bundled Quran assets; there is no search API. The kit's
 * demo data carries transliterated keywords ("sabr"), which real Urdu text does not, so a
 * topic tag searches the Urdu/Arabic word it stands for rather than its label.
 */
@HiltViewModel
class SearchViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val searchAyahs: SearchAyahsUseCase,
    private val getAyahByReference: GetAyahByReferenceUseCase,
    private val getSurahList: GetSurahListUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(
        SearchUiState(
            recent = SettingsPreferences.getRecentSearches(context),
            topics = topics(),
            quickRefs = QUICK_REFS,
        ),
    )
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null
    private var surahs: List<SurahSummary> = emptyList()

    fun onIntent(intent: SearchIntent) {
        when (intent) {
            is SearchIntent.QueryChanged -> {
                _state.value = _state.value.copy(query = intent.value)
                restartSearch(intent.value)
            }

            is SearchIntent.SuggestionTapped -> {
                _state.value = _state.value.copy(query = intent.value)
                restartSearch(intent.value)
            }

            SearchIntent.ClearQuery -> {
                searchJob?.cancel()
                _state.value = _state.value.copy(
                    query = "",
                    results = emptyList(),
                    searching = false,
                    capped = false,
                    // Re-read so a query remembered during this session shows up at once.
                    recent = SettingsPreferences.getRecentSearches(context),
                )
            }

            is SearchIntent.ScopeSelected -> {
                _state.value = _state.value.copy(scope = intent.index)
                restartSearch(_state.value.query)
            }

            // The shell opens the reader; nothing to reduce here.
            is SearchIntent.OpenResult -> Unit
        }
    }

    /**
     * Debounced so a fast typist does not start a scan per keystroke. The previous job is
     * cancelled first, so only the newest query can ever write results.
     */
    private fun restartSearch(query: String) {
        searchJob?.cancel()

        if (query.isBlank()) {
            _state.value = _state.value.copy(results = emptyList(), searching = false, capped = false)
            return
        }

        _state.value = _state.value.copy(searching = true)
        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_MS)

            val scope = SearchScope.atIndex(_state.value.scope)
            val rows = withContext(Dispatchers.Default) {
                if (surahs.isEmpty()) surahs = getSurahList()
                val hits = referenceMatch(query)?.let(::listOf)
                    ?: searchAyahs(query, scope, RESULT_LIMIT)
                hits.map { it.toRow(query) }
            }

            _state.value = _state.value.copy(
                results = rows,
                searching = false,
                capped = rows.size == RESULT_LIMIT,
            )

            // Only queries that found something are worth offering again.
            if (rows.isNotEmpty()) {
                SettingsPreferences.addRecentSearch(context, query)
            }
        }
    }

    /**
     * "2:255" opens that exact ayah instead of running a text scan — the kit's "Jump to a
     * reference" card exists for precisely this.
     */
    private fun referenceMatch(query: String): AyahContent? {
        val match = REFERENCE_PATTERN.matchEntire(query.trim()) ?: return null
        val surahId = match.groupValues[1].toIntOrNull() ?: return null
        val ayahNumber = match.groupValues[2].toIntOrNull() ?: return null
        return getAyahByReference(surahId, ayahNumber)
    }

    private fun AyahContent.toRow(query: String): SearchResultRow {
        val name = surahs.firstOrNull { it.id == surahId }?.nameEnglish.orEmpty()
        // Highlight is located in the raw text, which only works when the user typed the
        // word as it is written. Matching itself is far more forgiving; see
        // LocalQuranDataSource.normalizeForSearch.
        val at = urduTranslation.indexOf(query.trim(), ignoreCase = true)

        return SearchResultRow(
            key = "$surahId:$ayahNumber",
            reference = "$surahId:$ayahNumber",
            surahName = name,
            surahId = surahId,
            ayahNumber = ayahNumber,
            arabic = arabic,
            translation = urduTranslation,
            highlightStart = at.takeIf { it >= 0 },
            highlightEnd = if (at >= 0) at + query.trim().length else null,
        )
    }

    /**
     * The kit's six topics. Labels are translated; the search terms are not — they are the
     * Urdu words that actually occur in the translation, so they stay put in every locale.
     */
    private fun topics(): List<SearchTopic> = listOf(
        SearchTopic(context.getString(R.string.atq_topic_sabr), "صبر"),
        SearchTopic(context.getString(R.string.atq_topic_shukr), "شکر"),
        SearchTopic(context.getString(R.string.atq_topic_rizq), "رزق"),
        SearchTopic(context.getString(R.string.atq_topic_tawbah), "توبہ"),
        SearchTopic(context.getString(R.string.atq_topic_rahman), "مہربان"),
        SearchTopic(context.getString(R.string.atq_topic_aasani), "آسانی"),
    )

    private companion object {
        const val DEBOUNCE_MS = 220L

        /** Enough to fill the screen many times over; past this nobody scrolls. */
        const val RESULT_LIMIT = 100

        val REFERENCE_PATTERN = Regex("""(\d{1,3})\s*[:：]\s*(\d{1,3})""")

        /** The kit's three example references. */
        val QUICK_REFS = listOf("2:255", "2:153", "94:6")
    }
}
