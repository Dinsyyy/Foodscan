package com.dinsy.foodscan.ui.profile

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dinsy.foodscan.data.AllergyProfile
import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.ml.Dictionary
import com.dinsy.foodscan.ui.components.FoodScanCard
import com.dinsy.foodscan.ui.components.FoodScanHeader
import com.dinsy.foodscan.ui.theme.FoodScanTheme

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

private fun allergenSubtext(id: String): String = when (id) {
    "milk" -> "Kasein, whey, laktosa"
    "egg" -> "Putih, kuning, albumin"
    "gluten" -> "Gandum, terigu, barley"
    "peanut" -> "Kacang tanah, arachis"
    "soy" -> "Kedelai, lesitin, tahu"
    "seafood" -> "Ikan, udang, kerang"
    "treenut" -> "Almond, hazelnut, mede"
    "sesame" -> "Wijen, minyak wijen"
    "sulfite" -> "Sulfit, SO2, metabisulfit"
    "celery" -> "Seledri dan turunannya"
    "mustard" -> "Biji dan saus mustard"
    "lupin" -> "Tepung biji lupin"
    else -> "Alergen umum"
}

@Composable
fun ProfileScreen(
    profile: AllergyProfile,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    val allergens = Dictionary.entries.filter { it.category == MatchCategory.ALLERGEN }
    val selectedCount = profile.selected.size

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        FoodScanHeader(
            title = "Profil",
            subtitle = "Pilih alergen yang ingin dipantau"
        )

        FoodScanCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = colors.primaryContainer,
            borderColor = colors.safeBorder,
            shapeRadius = 24.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selectedCount.toString(),
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.primary,
                    )
                    Text(
                        text = if (selectedCount == 0) {
                            "Belum ada alergen dipantau"
                        } else {
                            "alergen dipantau dari profilmu"
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.textPrimary,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Bahan yang dipilih akan diberi peringatan prioritas saat terdeteksi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(colors.surface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedCount == 0) "🛡️" else "✓",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.primary,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Daftar Alergen",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            Text(
                text = "${allergens.size} item",
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            allergens.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { entry ->
                        AllergenTile(
                            id = entry.id,
                            name = entry.name,
                            selected = entry.id in profile.selected,
                            onClick = { profile.toggle(entry.id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun AllergenTile(
    id: String,
    name: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    val cardBg by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surface,
        label = "allergen_bg"
    )
    val cardBorder by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.border,
        label = "allergen_border"
    )

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(if (selected) 1.5.dp else 1.dp, cardBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = allergenEmoji(id),
                    style = MaterialTheme.typography.headlineMedium,
                )
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (selected) colors.primary else Color.Transparent)
                        .border(
                            1.5.dp,
                            if (selected) colors.primary else colors.border,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Terpilih",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = allergenSubtext(id),
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
