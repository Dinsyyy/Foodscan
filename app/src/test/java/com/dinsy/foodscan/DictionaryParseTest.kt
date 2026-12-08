package com.dinsy.foodscan

import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel
import com.dinsy.foodscan.ml.Dictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DictionaryParseTest {

    private val sample = """
        {
          "version": 3,
          "allergens": [
            { "id": "milk", "name": "Susu", "aliases": ["susu", "milk"], "risk": "CAUTION" }
          ],
          "additives": [
            { "id": "e621", "name": "MSG", "aliases": ["msg", "penyedap rasa"], "risk": "CAUTION", "code": "e621" }
          ],
          "hazardous": [
            { "id": "boraks", "name": "Boraks", "aliases": ["boraks"], "risk": "HIGH" }
          ]
        }
    """.trimIndent()

    @Test
    fun parsesVersionCategoriesAndCodes() {
        val parsed = Dictionary.parse(sample)!!

        assertEquals(3, parsed.version)
        assertEquals(3, parsed.entries.size)

        val milk = parsed.entries.single { it.id == "milk" }
        assertEquals(MatchCategory.ALLERGEN, milk.category)
        assertEquals(RiskLevel.CAUTION, milk.risk)

        val msg = parsed.entries.single { it.id == "e621" }
        assertEquals(MatchCategory.ADDITIVE, msg.category)
        assertEquals("E621", msg.code)

        val boraks = parsed.entries.single { it.id == "boraks" }
        assertEquals(MatchCategory.HAZARDOUS, boraks.category)
        assertEquals(RiskLevel.HIGH, boraks.risk)
    }

    @Test
    fun invalidOrEmptyDictionaryReturnsNull() {
        assertNull(Dictionary.parse("not json"))
        assertNull(Dictionary.parse("""{"version":1}"""))
        assertNull(Dictionary.parse("""{"version":1,"allergens":[{"id":"x","aliases":[]}]}"""))
    }

    @Test
    fun seededDictionaryStillWorksBeforeAssetLoad() {
        assertTrue(Dictionary.entries.any { it.id == "milk" })
        assertTrue(Dictionary.byCode.containsKey("E621"))
    }
}
