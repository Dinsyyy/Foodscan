package com.dinsy.foodscan.data.remote

import android.content.Context
import com.dinsy.foodscan.data.local.ScanDatabase
import com.dinsy.foodscan.domain.IngredientMatch
import com.dinsy.foodscan.ml.Dictionary
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class OffProduct(
    val barcode: String,
    val name: String,
    val brands: String?,
    val ingredientsText: String,
    val matches: List<IngredientMatch>,
    val nutriScore: String?,
    val novaGroup: Int?,
)

sealed interface OffLookup {
    data class Found(val product: OffProduct) : OffLookup
    data object NotFound : OffLookup
    data object NetworkError : OffLookup
    data object ServerError : OffLookup
}

object OpenFoodFacts {
    private const val USER_AGENT = "FoodScan/1.0 (fudintoto@gmail.com)"
    private const val MAX_CACHE_AGE_MS = 30L * 24 * 60 * 60 * 1000
    private const val FIELDS =
        "code,product_name,product_name_id,brands,ingredients_text,ingredients_text_id," +
            "ingredients_text_en,allergens_tags,additives_tags,nutriscore_grade,nova_group"

    private val cache = HashMap<String, OffProduct>()
    private var database: ScanDatabase? = null

    fun init(context: Context) {
        database = ScanDatabase.get(context)
    }

    suspend fun fetch(barcode: String): OffLookup = withContext(Dispatchers.IO) {
        val code = barcode.filter { it.isDigit() }
        if (code.isEmpty()) return@withContext OffLookup.NotFound
        cache[code]?.let { return@withContext OffLookup.Found(it) }

        database?.loadOffProduct(code, MAX_CACHE_AGE_MS)?.let { body ->
            parse(code, body)?.let { product ->
                cache[code] = product
                return@withContext OffLookup.Found(product)
            }
        }

        val url = URL("https://world.openfoodfacts.org/api/v2/product/$code.json?fields=$FIELDS")
        val connection = url.openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.setRequestProperty("User-Agent", USER_AGENT)
            connection.setRequestProperty("Accept", "application/json")
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            val response = connection.responseCode
            if (response == HttpURLConnection.HTTP_NOT_FOUND) {
                return@withContext OffLookup.NotFound
            }
            if (response !in 200..299) {
                return@withContext OffLookup.ServerError
            }

            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val product = parse(code, body) ?: return@withContext OffLookup.NotFound
            cache[code] = product
            database?.saveOffProduct(code, body)
            OffLookup.Found(product)
        } catch (_: Throwable) {
            OffLookup.NetworkError
        } finally {
            connection.disconnect()
        }
    }

    internal fun parse(code: String, body: String): OffProduct? {
        val root = JSONObject(body)
        if (root.optInt("status") != 1) return null
        val product = root.optJSONObject("product") ?: return null

        val name = product.optString("product_name")
            .ifBlank { product.optString("product_name_id") }
            .ifBlank { "Produk $code" }
        return OffProduct(
            barcode = code,
            name = name,
            brands = product.optString("brands").ifBlank { null },
            ingredientsText = product.optString("ingredients_text_id")
                .ifBlank { product.optString("ingredients_text") }
                .ifBlank { product.optString("ingredients_text_en") },
            matches = Dictionary.matchOffTags(
                allergenTags = product.optJSONArray("allergens_tags").toStringList(),
                additiveTags = product.optJSONArray("additives_tags").toStringList(),
            ),
            nutriScore = product.optString("nutriscore_grade").lowercase()
                .takeIf { it in setOf("a", "b", "c", "d", "e") },
            novaGroup = product.optInt("nova_group").takeIf { it in 1..4 },
        )
    }

    private fun JSONArray?.toStringList(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
}
