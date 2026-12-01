package com.example.asanquran.domain.model

import androidx.room.Entity

/**
 * A surah whose recitation is fully on disk, for one reciter.
 *
 * The row is only written once every ayah of the surah has landed, so its presence is the
 * answer to "is this downloaded?" — the index chip and the downloads screen never have to
 * stat hundreds of files to find out.
 *
 * Keyed by surah *and* reciter: the same surah can be downloaded in more than one voice,
 * and switching reciter must not make the app claim files it does not have.
 */
@Entity(tableName = "downloaded_surah", primaryKeys = ["surahId", "reciterKey"])
data class DownloadedSurahEntity(
    val surahId: Int,
    val reciterKey: String,
    val ayahCount: Int,
    val bytes: Long,
    val completedAt: Long,
)
