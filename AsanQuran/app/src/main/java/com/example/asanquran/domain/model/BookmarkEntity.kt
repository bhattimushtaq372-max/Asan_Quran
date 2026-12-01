package com.example.asanquran.domain.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val surahNo: Int,

    val ayahNo: Int,

    val juzNo: Int,

    val surahName: String,

    val surahRef: String,

    val category: String,

    val type: String,

    val arabic: String,

    val translation: String,

    val note: String = "",

    val createdAt: Long = System.currentTimeMillis()
)