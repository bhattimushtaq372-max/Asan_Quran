package com.example.asanquran

import android.app.Application
import com.example.asanquran.presentation.utils.LocalePreferenceManager
import com.example.asanquran.presentation.utils.ThemePreferenceManager
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AsanQuranApplication : Application(){
    override fun onCreate() {
        super.onCreate()

        LocalePreferenceManager.applySavedLanguage(this)

        val savedTheme = ThemePreferenceManager.getSavedTheme(this)
        ThemePreferenceManager.applyTheme(savedTheme)
    }
}
