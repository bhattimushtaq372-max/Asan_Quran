package com.example.asanquran.domain.repository

import com.example.asanquran.domain.dao.ReadingDayDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Streak length and time read this month, derived from the `reading_day` table. */
data class ReadingStats(
    val streakDays: Int = 0,
    val secondsThisMonth: Long = 0,
)

@Singleton
class ReadingStatsRepository @Inject constructor(
    private val dao: ReadingDayDao,
) {

    /** Call while the reader is open. Adds to today's total. */
    suspend fun record(seconds: Long) {
        if (seconds <= 0) return
        dao.addSeconds(today(), seconds)
    }

    fun observeStats(): Flow<ReadingStats> =
        combine(
            dao.observeDays().map { days -> streakOf(days.map { it.date }) },
            dao.observeSecondsSince(firstOfMonth()),
        ) { streak, seconds ->
            ReadingStats(streakDays = streak, secondsThisMonth = seconds)
        }

    /**
     * Consecutive days ending today — or ending yesterday, so a streak is not declared
     * broken before the user has had today to read.
     */
    private fun streakOf(datesDesc: List<String>): Int {
        if (datesDesc.isEmpty()) return 0
        val days = datesDesc.toHashSet()

        val cursor = Calendar.getInstance()
        if (!days.contains(format(cursor))) {
            cursor.add(Calendar.DAY_OF_YEAR, -1)
            if (!days.contains(format(cursor))) return 0
        }

        var streak = 0
        while (days.contains(format(cursor))) {
            streak++
            cursor.add(Calendar.DAY_OF_YEAR, -1)
        }
        return streak
    }

    private fun today(): String = format(Calendar.getInstance())

    private fun firstOfMonth(): String = format(
        Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) },
    )

    private fun format(c: Calendar): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH),
    )
}
