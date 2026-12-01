package com.example.asanquran.di

import com.example.asanquran.data.repository.QuranRepositoryImpl
import com.example.asanquran.data.repository.SettingsRepositoryImpl
import com.example.asanquran.domain.repository.QuranRepository
import com.example.asanquran.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindQuranRepository(impl: QuranRepositoryImpl): QuranRepository
}
