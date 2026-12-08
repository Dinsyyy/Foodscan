package com.dinsy.foodscan.ml

import android.content.Context
import com.dinsy.foodscan.domain.IngredientMatch
import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel
import org.json.JSONArray
import org.json.JSONObject

data class DictionaryEntry(
    val id: String,
    val name: String,
    val aliases: List<String>,
    val category: MatchCategory,
    val risk: RiskLevel,
    val code: String? = null,
)

object Dictionary {
    private const val ASSET = "dictionary.json"

    private val seed = listOf(
        DictionaryEntry("milk", "Susu", listOf("susu", "susu bubuk", "kasein", "whey", "laktosa", "mentega", "keju", "krim", "milk"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),
        DictionaryEntry("egg", "Telur", listOf("telur", "putih telur", "kuning telur", "albumin", "egg"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),
        DictionaryEntry("gluten", "Gluten / Gandum", listOf("gluten", "gandum", "terigu", "wheat", "barley", "rye"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),
        DictionaryEntry("peanut", "Kacang Tanah", listOf("kacang tanah", "peanut", "arachis"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),
        DictionaryEntry("soy", "Kedelai", listOf("kedelai", "soy", "soya", "soybean"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),
        DictionaryEntry("seafood", "Seafood", listOf("ikan", "udang", "kepiting", "kerang", "cumi", "seafood", "fish", "shrimp"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),
        DictionaryEntry("treenut", "Kacang Pohon", listOf("almond", "hazelnut", "mete", "walnut", "pistachio", "kacang pohon"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),
        DictionaryEntry("sesame", "Wijen", listOf("wijen", "sesame"), MatchCategory.ALLERGEN, RiskLevel.CAUTION),

        DictionaryEntry("e621", "Monosodium Glutamat", listOf("msg", "monosodium glutamat", "penyedap rasa"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E621"),
        DictionaryEntry("e102", "Tartrazin", listOf("tartrazin", "tartrazine", "yellow 5", "ci 19140"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E102"),
        DictionaryEntry("e211", "Natrium Benzoat", listOf("natrium benzoat", "sodium benzoate", "benzoat"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E211"),
        DictionaryEntry("e202", "Kalium Sorbat", listOf("kalium sorbat", "potassium sorbate", "sorbat"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E202"),
        DictionaryEntry("e951", "Aspartam", listOf("aspartam", "aspartame"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E951"),
        DictionaryEntry("e954", "Sakarin", listOf("sakarin", "saccharin"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E954"),
        DictionaryEntry("e250", "Natrium Nitrit", listOf("natrium nitrit", "sodium nitrite", "nitrit"), MatchCategory.ADDITIVE, RiskLevel.HIGH, "E250"),
        DictionaryEntry("e320", "BHA", listOf("bha", "butylated hydroxyanisole"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E320"),
        DictionaryEntry("e321", "BHT", listOf("bht", "butylated hydroxytoluene"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E321"),
        DictionaryEntry("e407", "Karagenan", listOf("karagenan", "carrageenan"), MatchCategory.ADDITIVE, RiskLevel.CAUTION, "E407"),
        DictionaryEntry("e415", "Xanthan Gum", listOf("xanthan", "xanthan gum"), MatchCategory.ADDITIVE, RiskLevel.LOW, "E415"),
        DictionaryEntry("e330", "Asam Sitrat", listOf("asam sitrat", "citric acid"), MatchCategory.ADDITIVE, RiskLevel.LOW, "E330"),
        DictionaryEntry("e150", "Pewarna Karamel", listOf("karamel", "caramel color", "caramel"), MatchCategory.ADDITIVE, RiskLevel.LOW, "E150"),

        DictionaryEntry("rhodamin", "Rhodamin B", listOf("rhodamin b", "rodamin b", "ci 45170"), MatchCategory.HAZARDOUS, RiskLevel.HIGH),
        DictionaryEntry("boraks", "Boraks", listOf("boraks", "borax", "asam borat"), MatchCategory.HAZARDOUS, RiskLevel.HIGH),
        DictionaryEntry("formalin", "Formalin", listOf("formalin", "formaldehida", "formaldehyde"), MatchCategory.HAZARDOUS, RiskLevel.HIGH),
        DictionaryEntry("timbal", "Timbal (Pb)", listOf("timbal", "plumbum", "lead"), MatchCategory.HAZARDOUS, RiskLevel.HIGH),
        DictionaryEntry("merkuri", "Merkuri (Hg)", listOf("merkuri", "raksa", "mercury"), MatchCategory.HAZARDOUS, RiskLevel.HIGH),
    )

    @Volatile
    private var allEntries: List<DictionaryEntry> = seed

    @Volatile
    private var codeMap: Map<String, DictionaryEntry> = buildCodeMap(seed)

    @Volatile
    private var idMap: Map<String, DictionaryEntry> = seed.associateBy { it.id }

    var version: Int = 0
        private set

    val entries: List<DictionaryEntry> get() = allEntries
    val byCode: Map<String, DictionaryEntry> get() = codeMap
    val byId: Map<String, DictionaryEntry> get() = idMap

    fun init(context: Context) {
        val json = runCatching {
            context.assets.open(ASSET).bufferedReader().use { it.readText() }
        }.getOrNull() ?: return
        load(json)
    }

    internal fun load(json: String) {
        val parsed = parse(json) ?: return
        allEntries = parsed.entries
        codeMap = buildCodeMap(parsed.entries)
        idMap = parsed.entries.associateBy { it.id }
        version = parsed.version
    }

    internal data class Parsed(val version: Int, val entries: List<DictionaryEntry>)

    internal fun parse(json: String): Parsed? = runCatching {
        val root = JSONObject(json)
        val entries = buildList {
            addAll(parseCategory(root.optJSONArray("allergens"), MatchCategory.ALLERGEN))
            addAll(parseCategory(root.optJSONArray("additives"), MatchCategory.ADDITIVE))
            addAll(parseCategory(root.optJSONArray("hazardous"), MatchCategory.HAZARDOUS))
        }
        if (entries.isEmpty()) null else Parsed(root.optInt("version", 0), entries)
    }.getOrNull()

    private fun parseCategory(array: JSONArray?, category: MatchCategory): List<DictionaryEntry> {
        if (array == null) return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val obj = array.optJSONObject(index) ?: return@mapNotNull null
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val aliases = obj.optJSONArray("aliases").toStringList()
            if (aliases.isEmpty()) return@mapNotNull null
            DictionaryEntry(
                id = id,
                name = obj.optString("name").ifBlank { id },
                aliases = aliases,
                category = category,
                risk = runCatching { RiskLevel.valueOf(obj.optString("risk")) }
                    .getOrDefault(RiskLevel.CAUTION),
                code = obj.optString("code").ifBlank { null }?.uppercase(),
            )
        }
    }

    private fun JSONArray?.toStringList(): List<String> =
        if (this == null) emptyList() else (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }

    private fun buildCodeMap(entries: List<DictionaryEntry>): Map<String, DictionaryEntry> =
        entries.filter { it.code != null }.associateBy { it.code!!.uppercase() }

    private val offTagAliases = mapOf(
        "nuts" to "treenut",
        "tree-nuts" to "treenut",
        "soybeans" to "soy",
        "eggs" to "egg",
        "sesame-seeds" to "sesame",
        "crustaceans" to "seafood",
        "molluscs" to "seafood",
        "fish" to "seafood",
        "wheat" to "gluten",
        "sulphites" to "sulfite",
        "sulfites" to "sulfite",
    )

    fun matchOffTags(allergenTags: List<String>, additiveTags: List<String>): List<IngredientMatch> {
        val found = LinkedHashMap<String, IngredientMatch>()
        (allergenTags + additiveTags).forEach { tag ->
            val key = tag.substringAfter(':')
            val entry = byId[offTagAliases[key] ?: key] ?: byCode[key.uppercase()]
            if (entry != null) found[entry.id] = entry.toMatch(tag)
        }
        return found.values.toList()
    }

    private fun DictionaryEntry.toMatch(alias: String) = IngredientMatch(
        id = id,
        displayName = name,
        matchedAlias = alias,
        category = category,
        risk = risk,
        code = code,
    )
}
