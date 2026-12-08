package com.dinsy.foodscan.domain

enum class MatchCategory { ALLERGEN, ADDITIVE, HAZARDOUS }

enum class RiskLevel { LOW, CAUTION, HIGH }

enum class ScanSource { LABEL, OPEN_FOOD_FACTS }

data class IngredientMatch(
    val id: String,
    val displayName: String,
    val matchedAlias: String,
    val category: MatchCategory,
    val risk: RiskLevel,
    val isPersonal: Boolean = false,
    val code: String? = null,
)

data class ScanResult(
    val rawText: String,
    val matches: List<IngredientMatch>,
    val timestamp: Long = System.currentTimeMillis(),
    val source: ScanSource = ScanSource.LABEL,
    val productName: String? = null,
    val barcode: String? = null,
    val nutriScore: String? = null,
    val novaGroup: Int? = null,
    val hasIngredients: Boolean = true,
) {
    val hasWarning: Boolean
        get() = matches.any { it.category == MatchCategory.HAZARDOUS || it.isPersonal || it.category == MatchCategory.ADDITIVE }
}

data class DeviceOrientation(
    val pitch: Float = 0f,
    val roll: Float = 0f,
) {
    val isLevel: Boolean
        get() = kotlin.math.abs(pitch) <= 5f && kotlin.math.abs(roll) <= 5f
}
