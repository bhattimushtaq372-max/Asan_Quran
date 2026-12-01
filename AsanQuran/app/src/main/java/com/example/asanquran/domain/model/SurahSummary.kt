package com.example.asanquran.domain.model

data class SurahSummary(
    val id: Int,
    val nameArabic: String,
    val nameUrdu: String,
    val nameEnglish: String,
    val versesCount: Int,
    val revelationType: RevelationType,
    val paraStart: Int
)

enum class RevelationType {
    MAKKI,
    MADANI
}
