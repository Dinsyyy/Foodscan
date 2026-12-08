package com.dinsy.foodscan

import com.dinsy.foodscan.data.remote.OpenFoodFacts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenFoodFactsParseTest {

    private val sample = """
        {
          "code": "3017624010701",
          "product": {
            "product_name": "Nutella",
            "brands": "Ferrero",
            "ingredients_text_id": "Gula, minyak sawit, kacang hazel, susu bubuk, lesitin kedelai",
            "allergens_tags": ["en:milk", "en:nuts", "en:soybeans"],
            "additives_tags": ["en:e322", "en:e621"],
            "nutriscore_grade": "e",
            "nova_group": 4
          },
          "status": 1
        }
    """.trimIndent()

    @Test
    fun parsesProductWithStructuredTags() {
        val product = OpenFoodFacts.parse("3017624010701", sample)!!

        assertEquals("Nutella", product.name)
        assertEquals("Ferrero", product.brands)
        assertEquals("e", product.nutriScore)
        assertEquals(4, product.novaGroup)
        assertTrue(product.matches.any { it.id == "milk" })
        assertTrue(product.matches.any { it.id == "treenut" })
        assertTrue(product.matches.any { it.id == "soy" })
        assertTrue(product.matches.any { it.id == "e621" })
    }

    @Test
    fun missingProductReturnsNull() {
        assertNull(OpenFoodFacts.parse("000", """{"status":0,"status_verbose":"product not found"}"""))
    }

    @Test
    fun incompleteProductHasNoIngredientsAndNoScore() {
        val body = """
            {
              "code": "8991002102668",
              "product": {
                "product_name": "Excelso",
                "allergens_tags": [],
                "additives_tags": [],
                "nutriscore_grade": "unknown"
              },
              "status": 1
            }
        """.trimIndent()

        val product = OpenFoodFacts.parse("8991002102668", body)!!

        assertEquals("Excelso", product.name)
        assertTrue(product.ingredientsText.isBlank())
        assertTrue(product.matches.isEmpty())
        assertNull(product.nutriScore)
        assertNull(product.novaGroup)
    }
}
