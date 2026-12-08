package com.dinsy.foodscan

import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel
import com.dinsy.foodscan.ml.DictionaryEntry
import com.dinsy.foodscan.ui.dictionary.filterDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryFilterTest {

    private val entries = listOf(
        DictionaryEntry("milk", "Susu", listOf("susu", "milk"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),
        DictionaryEntry("e621", "MSG", listOf("penyedap rasa", "msg"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E621"),
        DictionaryEntry("boraks", "Boraks", listOf("boraks"), MatchCategory.HAZARDOUS, RiskLevel.HIGH),
    )

    @Test
    fun searchesByNameAliasAndCode() {
        assertEquals(listOf("milk"), filterDictionary(entries, "susu", null).map { it.id })
        assertEquals(listOf("e621"), filterDictionary(entries, "E621", null).map { it.id })
        assertEquals(listOf("e621"), filterDictionary(entries, "penyedap", null).map { it.id })
    }

    @Test
    fun filtersByCategory() {
        val result = filterDictionary(entries, "", MatchCategory.HAZARDOUS)
        assertEquals(1, result.size)
        assertEquals("boraks", result.first().id)
    }

    @Test
    fun combinesCategoryAndQuery() {
        assertTrue(filterDictionary(entries, "susu", MatchCategory.ADDITIVE).isEmpty())
    }

    @Test
    fun unknownQueryReturnsEmpty() {
        assertTrue(filterDictionary(entries, "tidakada", null).isEmpty())
    }
}
