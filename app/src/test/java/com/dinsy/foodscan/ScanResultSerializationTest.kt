package com.dinsy.foodscan

import com.dinsy.foodscan.data.local.ScanCodec
import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel
import com.dinsy.foodscan.domain.ScanResult
import com.dinsy.foodscan.domain.ScanSource
import com.dinsy.foodscan.domain.IngredientMatch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScanResultSerializationTest {

    @Test
    fun scanResultRoundTripsThroughJson() {
        val original = ScanResult(
            rawText = "Gula, susu bubuk, E621",
            matches = listOf(
                IngredientMatch("milk", "Susu", "susu bubuk", MatchCategory.ALLERGEN, RiskLevel.HIGH, true),
                IngredientMatch("e621", "MSG", "E621", MatchCategory.ADDITIVE, RiskLevel.CAUTION, false, "E621"),
            ),
            timestamp = 123L,
            source = ScanSource.OPEN_FOOD_FACTS,
            productName = "Test",
            barcode = "899",
            nutriScore = "d",
            novaGroup = 4,
            hasIngredients = true,
        )

        val restored = ScanCodec.toScanResult(ScanCodec.toEntity(original))

        assertEquals(original.rawText, restored.rawText)
        assertEquals(original.timestamp, restored.timestamp)
        assertEquals(ScanSource.OPEN_FOOD_FACTS, restored.source)
        assertEquals("d", restored.nutriScore)
        assertEquals(4, restored.novaGroup)
        assertTrue(restored.hasIngredients)
        assertEquals(2, restored.matches.size)
        assertTrue(restored.matches.first().isPersonal)
        assertEquals("E621", restored.matches.last().code)
    }
}
