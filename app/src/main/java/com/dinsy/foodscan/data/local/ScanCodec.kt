package com.dinsy.foodscan.data.local

import com.dinsy.foodscan.domain.IngredientMatch
import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel
import com.dinsy.foodscan.domain.ScanResult
import com.dinsy.foodscan.domain.ScanSource
import org.json.JSONArray
import org.json.JSONObject

object ScanCodec {
    fun toEntity(result: ScanResult) = ScanEntity(
        timestamp = result.timestamp,
        rawText = result.rawText,
        source = result.source.name,
        productName = result.productName,
        barcode = result.barcode,
        nutriScore = result.nutriScore,
        novaGroup = result.novaGroup,
        hasIngredients = result.hasIngredients,
        matchesJson = result.matches.toJson(),
    )

    fun toScanResult(entity: ScanEntity) = ScanResult(
        rawText = entity.rawText,
        matches = entity.matchesJson.toMatches(),
        timestamp = entity.timestamp,
        source = runCatching { ScanSource.valueOf(entity.source) }.getOrDefault(ScanSource.LABEL),
        productName = entity.productName,
        barcode = entity.barcode,
        nutriScore = entity.nutriScore,
        novaGroup = entity.novaGroup,
        hasIngredients = entity.hasIngredients,
    )

    private fun List<IngredientMatch>.toJson(): String {
        val array = JSONArray()
        forEach { match ->
            array.put(
                JSONObject()
                    .put("id", match.id)
                    .put("name", match.displayName)
                    .put("alias", match.matchedAlias)
                    .put("category", match.category.name)
                    .put("risk", match.risk.name)
                    .put("personal", match.isPersonal)
                    .put("code", match.code)
            )
        }
        return array.toString()
    }

    private fun String.toMatches(): List<IngredientMatch> = runCatching {
        val array = JSONArray(this)
        (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            IngredientMatch(
                id = obj.optString("id"),
                displayName = obj.optString("name"),
                matchedAlias = obj.optString("alias"),
                category = runCatching { MatchCategory.valueOf(obj.optString("category")) }
                    .getOrDefault(MatchCategory.ALLERGEN),
                risk = runCatching { RiskLevel.valueOf(obj.optString("risk")) }
                    .getOrDefault(RiskLevel.CAUTION),
                isPersonal = obj.optBoolean("personal"),
                code = obj.optString("code").ifBlank { null },
            )
        }
    }.getOrDefault(emptyList())
}
