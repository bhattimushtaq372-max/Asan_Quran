package com.example.asanquran

import com.example.asanquran.data.local.datastore.SurahCatalog
import org.junit.Test

import org.junit.Assert.*

class ExampleUnitTest {
    @Test
    fun surahCatalog_containsAll114Surahs() {
        assertEquals(114, SurahCatalog.all.size)
        assertEquals((1..114).toList(), SurahCatalog.all.map { it.id })
    }

    @Test
    fun surahCatalog_ayahCountsMatchFullQuran() {
        assertEquals(6236, SurahCatalog.all.sumOf { it.versesCount })
    }
}
