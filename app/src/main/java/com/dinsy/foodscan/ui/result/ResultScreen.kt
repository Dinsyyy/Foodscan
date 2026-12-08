package com.dinsy.foodscan.ui.result

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dinsy.foodscan.domain.IngredientMatch
import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.domain.RiskLevel
import com.dinsy.foodscan.domain.ScanResult
import com.dinsy.foodscan.domain.ScanSource
import com.dinsy.foodscan.ui.components.FoodScanBadge
import com.dinsy.foodscan.ui.components.FoodScanButton
import com.dinsy.foodscan.ui.components.FoodScanCard
import com.dinsy.foodscan.ui.components.FoodScanHeader
import com.dinsy.foodscan.ui.theme.FoodScanTheme
import java.text.DateFormat
import java.util.Date

private fun IngredientMatch.accentColor(theme: com.dinsy.foodscan.ui.theme.CustomColors): Color = when {
    isPersonal -> theme.allergen
    category == MatchCategory.HAZARDOUS -> theme.hazardous
    category == MatchCategory.ADDITIVE -> theme.additive
    else -> theme.primary
}

private fun IngredientMatch.badgeBg(theme: com.dinsy.foodscan.ui.theme.CustomColors): Color = when {
    isPersonal -> theme.allergenBg
    category == MatchCategory.HAZARDOUS -> theme.hazardousBg
    category == MatchCategory.ADDITIVE -> theme.additiveBg
    else -> theme.safeBg
}

private fun IngredientMatch.badgeBorder(theme: com.dinsy.foodscan.ui.theme.CustomColors): Color = when {
    isPersonal -> theme.allergenBorder
    category == MatchCategory.HAZARDOUS -> theme.hazardousBorder
    category == MatchCategory.ADDITIVE -> theme.additiveBorder
    else -> theme.safeBorder
}

private fun MatchCategory.label() = when (this) {
    MatchCategory.ALLERGEN -> "Alergen"
    MatchCategory.ADDITIVE -> "Aditif Makanan"
    MatchCategory.HAZARDOUS -> "Zat Berisiko"
}

private fun RiskLevel.label() = when (this) {
    RiskLevel.LOW -> "Risiko Rendah"
    RiskLevel.CAUTION -> "Perlu Perhatian"
    RiskLevel.HIGH -> "Risiko Tinggi"
}

private fun nutriScoreColor(
    grade: String,
    colors: com.dinsy.foodscan.ui.theme.CustomColors
): Color = when (grade.lowercase()) {
    "a", "b" -> colors.safe
    "c" -> colors.additive
    "d" -> colors.hazardous
    else -> colors.allergen
}

@Composable
fun ResultScreen(
    result: ScanResult,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    onScanAgain: (() -> Unit)? = null,
) {
    val colors = FoodScanTheme.colors
    val hasPersonalAllergen = result.matches.any { it.isPersonal }
    val hasHazardous = result.matches.any { it.category == MatchCategory.HAZARDOUS }
    val hasAdditive = result.matches.any { it.category == MatchCategory.ADDITIVE }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Modern Top Bar
        FoodScanHeader(
            title = "Hasil Pindai",
            subtitle = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(result.timestamp)),
            onBack = onBack
        )

        // Open Food Facts Product Card
        if (result.source == ScanSource.OPEN_FOOD_FACTS) {
            FoodScanCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = colors.surface,
                borderColor = colors.border,
                shapeRadius = 18.dp,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = result.productName ?: "Produk Open Food Facts",
                                style = MaterialTheme.typography.headlineMedium,
                                color = colors.textPrimary
                            )
                            result.barcode?.let {
                                Text(
                                    text = "Barcode $it",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textMuted
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        FoodScanBadge(
                            text = "Open Food Facts",
                            accentColor = colors.primary,
                            showDot = false
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        result.nutriScore?.let { grade ->
                            FoodScanBadge(
                                text = "Nutri-Score ${grade.uppercase()}",
                                accentColor = nutriScoreColor(grade, colors),
                                showDot = false
                            )
                        }
                        result.novaGroup?.let { group ->
                            FoodScanBadge(
                                text = "NOVA $group",
                                accentColor = colors.additive,
                                showDot = false
                            )
                        }
                    }
                }
            }
        }

        // Status Overview Banner Card
        val (bannerColor, bannerBg, bannerBorder, bannerTitle, bannerDesc) = when {
            !result.hasIngredients && result.matches.isEmpty() -> Tuple5(
                colors.textMuted,
                colors.surfaceVariant,
                colors.border,
                "Data Komposisi Belum Tersedia",
                "Produk ditemukan di Open Food Facts, tetapi daftar komposisinya belum diisi. Pindai label kemasan untuk analisis bahan."
            )
            hasPersonalAllergen -> Tuple5(
                colors.allergen,
                colors.allergenBg,
                colors.allergenBorder,
                "⚠️ Mengandung Alergen Profil Anda!",
                "Produk ini terdeteksi mengandung bahan yang tercantum dalam profil alergi yang Anda aktifkan."
            )
            hasHazardous -> Tuple5(
                colors.hazardous,
                colors.hazardousBg,
                colors.hazardousBorder,
                "⚠️ Terdeteksi Bahan Berisiko!",
                "Ditemukan zat atau bahan kimia yang memerlukan perhatian khusus atau pengawasan konsumsi."
            )
            hasAdditive -> Tuple5(
                colors.additive,
                colors.additiveBg,
                colors.additiveBorder,
                "ℹ️ Mengandung Bahan Aditif",
                "Ditemukan aditif pangan (pengawet/pewarna/penguat rasa). Periksa daftar di bawah."
            )
            else -> Tuple5(
                colors.safe,
                colors.safeBg,
                colors.safeBorder,
                "✓ Aman dari Alergen Profil Anda",
                "Berdasarkan label yang terbaca, tidak ditemukan alergen atau zat berisiko dari kamus."
            )
        }

        FoodScanCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = bannerBg,
            borderColor = bannerBorder,
            shapeRadius = 20.dp,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(bannerColor)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = bannerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = bannerColor
                    )
                }
                Text(
                    text = bannerDesc,
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.textPrimary,
                )
                if (!result.hasIngredients && result.matches.isEmpty() && onScanAgain != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    FoodScanButton(
                        text = "Pindai Label Kemasan",
                        onClick = onScanAgain,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Matched Ingredients Section
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Bahan Terdeteksi",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
            FoodScanBadge(
                text = "${result.matches.size} Cocok",
                accentColor = if (result.matches.isNotEmpty()) colors.primary else colors.textMuted,
                backgroundColor = colors.surfaceVariant,
                borderColor = colors.border,
                showDot = false
            )
        }

        if (result.matches.isEmpty()) {
            FoodScanCard(
                modifier = Modifier.fillMaxWidth(),
                backgroundColor = colors.surface,
                borderColor = colors.border,
                shapeRadius = 18.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (result.hasIngredients) "Tidak Ada Bahan Mencurigakan" else "Data Komposisi Belum Tersedia",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary
                    )
                    Text(
                        text = if (result.hasIngredients) {
                            "Tidak ada kata yang cocok dengan daftar alergen atau bahan berisiko."
                        } else {
                            "Database produk ini belum memuat daftar bahan. Hasil hanya dari tag alergen/aditif bila ada."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                }
            }
        } else {
            result.matches.forEach { match ->
                val accent = match.accentColor(colors)
                val badgeBg = match.badgeBg(colors)
                val badgeBorder = match.badgeBorder(colors)

                FoodScanCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.surface,
                    borderColor = if (match.isPersonal) colors.allergen.copy(alpha = 0.5f) else colors.border,
                    shapeRadius = 18.dp,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Colored Left Accent Indicator Strip
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(56.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accent)
                        )
                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = match.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary
                                )
                                FoodScanBadge(
                                    text = match.category.label(),
                                    accentColor = accent,
                                    backgroundColor = badgeBg,
                                    borderColor = badgeBorder
                                )
                            }

                            Text(
                                text = "Terdeteksi dari alias: \"${match.matchedAlias}\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FoodScanBadge(
                                    text = match.risk.label(),
                                    accentColor = when (match.risk) {
                                        RiskLevel.HIGH -> colors.allergen
                                        RiskLevel.CAUTION -> colors.additive
                                        RiskLevel.LOW -> colors.safe
                                    },
                                    showDot = false
                                )
                                match.code?.let { code ->
                                    Text(
                                        text = code,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.textMuted
                                    )
                                }
                                if (match.isPersonal) {
                                    Text(
                                        text = "• Profil Alergi Anda",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.allergen
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Raw OCR Text Container with Keywords Highlighted
        if (result.hasIngredients) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (result.source == ScanSource.OPEN_FOOD_FACTS) "Teks Komposisi (Open Food Facts)" else "Teks Label Terbaca",
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary
                )

                FoodScanCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = colors.surfaceVariant,
                    borderColor = colors.border,
                    shapeRadius = 16.dp,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
                ) {
                    Text(
                        text = highlightedText(result, colors),
                        style = MaterialTheme.typography.bodyLarge,
                        fontFamily = FontFamily.SansSerif,
                        color = colors.textPrimary
                    )
                }
            }
        }

        // Medical Disclaimer Box
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(14.dp))
                .padding(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Filled.Info,
                contentDescription = null,
                tint = colors.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Aplikasi ini bukan alat medis. Hasil deteksi didasarkan pada teks yang tertera pada kemasan dan bukan melalui uji laboratorium.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }

        Spacer(modifier = Modifier.height(20.dp))
    }
}

private fun highlightedText(
    result: ScanResult,
    colors: com.dinsy.foodscan.ui.theme.CustomColors
): AnnotatedString = buildAnnotatedString {
    append(result.rawText)
    val lower = result.rawText.lowercase()
    result.matches.forEach { match ->
        val needle = match.matchedAlias.lowercase()
        if (needle.isBlank()) return@forEach
        var index = lower.indexOf(needle)
        while (index >= 0) {
            val color = match.accentColor(colors)
            addStyle(
                SpanStyle(
                    color = color,
                    fontWeight = FontWeight.Bold,
                    background = color.copy(alpha = 0.15f),
                ),
                index,
                index + needle.length,
            )
            index = lower.indexOf(needle, index + needle.length)
        }
    }
}

private data class Tuple5<A, B, C, D, E>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D,
    val fifth: E
)
