package com.dinsy.foodscan

import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel
import com.dinsy.foodscan.ml.IngredientMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IngredientMatcherTest {

    @Test
    fun matchesAllergenAndAdditiveWithPunctuation() {
        val text = "Komposisi: Tepung terigu, gula, susu bubuk, pengemulsi (E407), dan pewarna tartrazin."
        val matches = IngredientMatcher().match(text)

        assertTrue(matches.any { it.id == "gluten" })
        assertTrue(matches.any { it.id == "milk" })
        assertTrue(matches.any { it.id == "e407" })
        assertTrue(matches.any { it.id == "e102" })
    }

    @Test
    fun userAllergyIsElevatedToHighRisk() {
        val matches = IngredientMatcher(userAllergies = setOf("milk")).match("Bahan: susu, gula")

        val milk = matches.single { it.id == "milk" }
        assertEquals(RiskLevel.HIGH, milk.risk)
        assertTrue(milk.isPersonal)
    }

    @Test
    fun eNumberWithoutDictionaryEntryIsMatchedByName() {
        val matches = IngredientMatcher().match("Mengandung E621 dan E102")

        assertEquals(2, matches.size)
        assertTrue(matches.all { it.category == MatchCategory.ADDITIVE })
    }

    @Test
    fun unknownTextProducesNoMatches() {
        assertTrue(IngredientMatcher().match("Air, gula, garam").isEmpty())
    }
}
