package com.dinsy.foodscan.ml

import com.dinsy.foodscan.domain.IngredientMatch
import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel

object IngredientNormalizer {
    fun normalize(text: String): String =
        text.lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
}

class IngredientMatcher(private val userAllergies: Set<String> = emptySet()) {

    fun match(rawText: String): List<IngredientMatch> {
        val normalized = " ${IngredientNormalizer.normalize(rawText)} "
        val found = LinkedHashMap<String, IngredientMatch>()

        Dictionary.entries.forEach { entry ->
            val alias = entry.aliases.firstOrNull { normalized.contains(" ${IngredientNormalizer.normalize(it)} ") }
                ?: return@forEach
            found[entry.id] = entry.toMatch(alias)
        }

        val eNumberRegex = Regex("\\bE\\s?\\d{3,4}[a-zA-Z]?\\b")
        eNumberRegex.findAll(rawText.uppercase()).forEach { hit ->
            val code = hit.value.replace(" ", "")
            val entry = Dictionary.byCode[code] ?: return@forEach
            found[entry.id] = entry.toMatch(hit.value)
        }

        return found.values.toList()
    }

    fun personalize(matches: List<IngredientMatch>): List<IngredientMatch> = matches.map { match ->
        val personal = match.category == MatchCategory.ALLERGEN && match.id in userAllergies
        if (personal) match.copy(isPersonal = true, risk = RiskLevel.HIGH) else match
    }

    private fun DictionaryEntry.toMatch(alias: String): IngredientMatch {
        val personal = category == MatchCategory.ALLERGEN && id in userAllergies
        return IngredientMatch(
            id = id,
            displayName = name,
            matchedAlias = alias,
            category = category,
            risk = if (personal) RiskLevel.HIGH else risk,
            isPersonal = personal,
            code = code,
        )
    }
}
