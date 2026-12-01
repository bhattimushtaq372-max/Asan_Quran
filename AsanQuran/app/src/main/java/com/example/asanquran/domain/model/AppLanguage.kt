package com.example.asanquran.domain.model

enum class AppLanguage(val code: String) {
    URDU("ur"),
    ARABIC("ar"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.find { it.code == code } ?: URDU
    }
}
