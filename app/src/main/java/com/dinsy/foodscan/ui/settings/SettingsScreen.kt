package com.dinsy.foodscan.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dinsy.foodscan.data.AllergyProfile
import com.dinsy.foodscan.data.AppSettings
import com.dinsy.foodscan.data.ScanHistory
import com.dinsy.foodscan.data.ThemeMode
import com.dinsy.foodscan.ml.Dictionary
import com.dinsy.foodscan.ui.components.ChevronRightIcon
import com.dinsy.foodscan.ui.components.FoodScanButton
import com.dinsy.foodscan.ui.components.FoodScanCard
import com.dinsy.foodscan.ui.components.FoodScanHeader
import com.dinsy.foodscan.ui.theme.FoodScanTheme

@Composable
fun SettingsScreen(
    settings: AppSettings,
    history: ScanHistory,
    profile: AllergyProfile,
    onOpenProfile: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }
    var showClearDialog by remember { mutableStateOf(false) }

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
            title = "Setelan",
            subtitle = "Tampilan, profil, dan informasi",
        )

        SectionTitle("Tampilan")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeOption(
                label = "Sistem",
                selected = settings.themeMode == ThemeMode.SYSTEM,
                onClick = { settings.updateThemeMode(ThemeMode.SYSTEM) },
                modifier = Modifier.weight(1f),
            )
            ThemeOption(
                label = "Terang",
                selected = settings.themeMode == ThemeMode.LIGHT,
                onClick = { settings.updateThemeMode(ThemeMode.LIGHT) },
                modifier = Modifier.weight(1f),
            )
            ThemeOption(
                label = "Gelap",
                selected = settings.themeMode == ThemeMode.DARK,
                onClick = { settings.updateThemeMode(ThemeMode.DARK) },
                modifier = Modifier.weight(1f),
            )
        }

        SectionTitle("Profil")
        SettingRow(
            icon = Icons.Filled.Person,
            title = "Profil alergi",
            subtitle = "${profile.selected.size} alergen dipantau",
            onClick = onOpenProfile,
        )

        SectionTitle("Bantuan")
        SettingRow(
            icon = Icons.Filled.List,
            title = "Panduan penggunaan",
            subtitle = "Cara memindai dan membaca hasil",
            onClick = onOpenGuide,
        )
        SettingRow(
            icon = Icons.Filled.Info,
            title = "Tentang FoodScan",
            subtitle = "Versi $versionName · Kamus v${Dictionary.version}",
            onClick = onOpenAbout,
        )

        SectionTitle("Data")
        FoodScanCard(
            modifier = Modifier.fillMaxWidth(),
            shapeRadius = 18.dp,
            contentPadding = PaddingValues(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Riwayat pindai",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = "${history.items.size} pindai tersimpan",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                FoodScanButton(
                    text = "Hapus",
                    onClick = { showClearDialog = true },
                    enabled = history.items.isNotEmpty(),
                    isSecondary = true,
                )
            }
        }

        SectionTitle("Sumber & Privasi")
        FoodScanCard(
            modifier = Modifier.fillMaxWidth(),
            shapeRadius = 18.dp,
            contentPadding = PaddingValues(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoLine("Data produk berasal dari Open Food Facts (ODbL).")
                InfoLine("OCR berjalan di perangkat; gambar label tidak diunggah.")
                InfoLine("Aplikasi bukan alat medis. Hasil mengikuti teks pada kemasan.")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Hapus semua riwayat?") },
            text = {
                Text("${history.items.size} pindai akan dihapus permanen dari perangkat.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        history.clear()
                        showClearDialog = false
                    }
                ) {
                    Text("Hapus", color = colors.allergen)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.headlineMedium,
        color = FoodScanTheme.colors.textPrimary,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun InfoLine(text: String) {
    Text(
        text = "• $text",
        style = MaterialTheme.typography.bodySmall,
        color = FoodScanTheme.colors.textSecondary,
    )
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = FoodScanTheme.colors
    FoodScanCard(
        modifier = Modifier.fillMaxWidth(),
        shapeRadius = 12.dp,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
            ChevronRightIcon()
        }
    }
}

@Composable
private fun ThemeOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.primaryContainer else colors.surface)
            .border(
                1.dp,
                if (selected) colors.primary else colors.border,
                RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (selected) colors.primary else colors.textMuted),
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.primary else colors.textSecondary,
        )
    }
}
