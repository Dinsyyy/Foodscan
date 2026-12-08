package com.dinsy.foodscan.ui.dictionary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel
import com.dinsy.foodscan.ml.Dictionary
import com.dinsy.foodscan.ml.DictionaryEntry
import com.dinsy.foodscan.ui.components.FoodScanBadge
import com.dinsy.foodscan.ui.components.FoodScanCard
import com.dinsy.foodscan.ui.components.FoodScanHeader
import com.dinsy.foodscan.ui.theme.FoodScanTheme

internal fun filterDictionary(
    entries: List<DictionaryEntry>,
    query: String,
    category: MatchCategory?,
): List<DictionaryEntry> {
    val q = query.trim().lowercase()
    return entries.filter { entry ->
        val categoryMatch = category == null || entry.category == category
        val queryMatch = q.isEmpty() ||
            entry.name.lowercase().contains(q) ||
            entry.id.lowercase().contains(q) ||
            entry.code?.lowercase()?.contains(q) == true ||
            entry.aliases.any { it.lowercase().contains(q) }
        categoryMatch && queryMatch
    }
}

private fun allergenEmoji(id: String): String = when (id) {
    "milk" -> "🥛"
    "egg" -> "🥚"
    "gluten" -> "🌾"
    "peanut" -> "🥜"
    "soy" -> "🫘"
    "seafood" -> "🦐"
    "treenut" -> "🌰"
    "sesame" -> "🌿"
    "sulfite" -> "🧪"
    "celery" -> "🥬"
    "mustard" -> "🌱"
    "lupin" -> "🫛"
    else -> "⚠️"
}

private fun MatchCategory.label(): String = when (this) {
    MatchCategory.ALLERGEN -> "Alergen"
    MatchCategory.ADDITIVE -> "Aditif"
    MatchCategory.HAZARDOUS -> "Zat Berisiko"
}

private fun RiskLevel.label(): String = when (this) {
    RiskLevel.LOW -> "Risiko Rendah"
    RiskLevel.CAUTION -> "Perlu Perhatian"
    RiskLevel.HIGH -> "Risiko Tinggi"
}

private fun RiskLevel.shortLabel(): String = when (this) {
    RiskLevel.LOW -> "Rendah"
    RiskLevel.CAUTION -> "Perhatian"
    RiskLevel.HIGH -> "Tinggi"
}

@Composable
fun DictionaryScreen(modifier: Modifier = Modifier) {
    val colors = FoodScanTheme.colors
    val entries = Dictionary.entries
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<MatchCategory?>(null) }
    val filtered = remember(entries, query, filter) { filterDictionary(entries, query, filter) }

    val allergenCount = entries.count { it.category == MatchCategory.ALLERGEN }
    val additiveCount = entries.count { it.category == MatchCategory.ADDITIVE }
    val hazardousCount = entries.count { it.category == MatchCategory.HAZARDOUS }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FoodScanHeader(
            title = "Kamus",
            subtitle = "$allergenCount alergen · $additiveCount aditif · $hazardousCount berisiko",
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            placeholder = {
                Text(
                    text = "Cari bahan, E-number, atau alias",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textMuted,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = colors.textMuted,
                )
            },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                value = allergenCount.toString(),
                label = "Alergen",
                accent = colors.allergen,
                background = colors.allergenBg,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                value = additiveCount.toString(),
                label = "Aditif",
                accent = colors.additive,
                background = colors.additiveBg,
                modifier = Modifier.weight(1f),
            )
            StatTile(
                value = hazardousCount.toString(),
                label = "Berisiko",
                accent = colors.hazardous,
                background = colors.hazardousBg,
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterPill(
                text = "Semua",
                selected = filter == null,
                onClick = { filter = null },
                modifier = Modifier.weight(1f),
            )
            FilterPill(
                text = "Alergen",
                selected = filter == MatchCategory.ALLERGEN,
                onClick = { filter = MatchCategory.ALLERGEN },
                modifier = Modifier.weight(1f),
            )
            FilterPill(
                text = "Aditif",
                selected = filter == MatchCategory.ADDITIVE,
                onClick = { filter = MatchCategory.ADDITIVE },
                modifier = Modifier.weight(1f),
            )
            FilterPill(
                text = "Berisiko",
                selected = filter == MatchCategory.HAZARDOUS,
                onClick = { filter = MatchCategory.HAZARDOUS },
                modifier = Modifier.weight(1f),
            )
        }

        if (filtered.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Bahan tidak ditemukan.\nCoba kata kunci atau filter lain.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textSecondary,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(filtered, key = { it.id }) { entry ->
                    DictionaryCard(entry)
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    value: String,
    label: String,
    accent: Color,
    background: Color,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    FoodScanCard(
        modifier = modifier,
        backgroundColor = background,
        borderColor = accent.copy(alpha = 0.22f),
        shapeRadius = 16.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = accent,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) colors.primary else colors.surfaceVariant)
            .border(
                1.dp,
                if (selected) colors.primary else colors.border,
                RoundedCornerShape(999.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun DictionaryCard(entry: DictionaryEntry) {
    val colors = FoodScanTheme.colors
    val accent = when (entry.category) {
        MatchCategory.ALLERGEN -> colors.allergen
        MatchCategory.ADDITIVE -> colors.additive
        MatchCategory.HAZARDOUS -> colors.hazardous
    }
    val background = when (entry.category) {
        MatchCategory.ALLERGEN -> colors.allergenBg
        MatchCategory.ADDITIVE -> colors.additiveBg
        MatchCategory.HAZARDOUS -> colors.hazardousBg
    }
    val icon = when (entry.category) {
        MatchCategory.ALLERGEN -> allergenEmoji(entry.id)
        MatchCategory.ADDITIVE -> "E"
        MatchCategory.HAZARDOUS -> "⚠️"
    }
    val detail = buildList {
        entry.code?.let { add(it) }
        if (entry.aliases.isNotEmpty()) add(entry.aliases.take(3).joinToString(", "))
    }.joinToString(" · ")

    FoodScanCard(
        modifier = Modifier.fillMaxWidth(),
        shapeRadius = 16.dp,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(background),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = icon,
                    style = MaterialTheme.typography.titleLarge,
                    color = accent,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = entry.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    FoodScanBadge(
                        text = entry.risk.shortLabel(),
                        accentColor = accent,
                        backgroundColor = background,
                        borderColor = accent.copy(alpha = 0.22f),
                        showDot = false,
                    )
                }
                Text(
                    text = entry.category.label(),
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    modifier = Modifier.padding(top = 2.dp),
                )
                if (detail.isNotBlank()) {
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}
