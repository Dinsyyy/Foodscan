package com.dinsy.foodscan.ui.history

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.activity.compose.BackHandler
import com.dinsy.foodscan.data.AllergyProfile
import com.dinsy.foodscan.data.ScanHistory
import com.dinsy.foodscan.domain.ScanResult
import com.dinsy.foodscan.domain.ScanSource
import com.dinsy.foodscan.ui.components.ChevronRightIcon
import com.dinsy.foodscan.ui.components.FoodScanBadge
import com.dinsy.foodscan.ui.components.FoodScanButton
import com.dinsy.foodscan.ui.components.FoodScanCard
import com.dinsy.foodscan.ui.components.FoodScanHeader
import com.dinsy.foodscan.ui.result.ResultScreen
import com.dinsy.foodscan.ui.theme.FoodScanTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val timeFormat = SimpleDateFormat("HH:mm", Locale("id", "ID"))
private val dayKeyFormat = SimpleDateFormat("yyyyMMdd", Locale.US)
private val dayLabelFormat = SimpleDateFormat("d MMMM yyyy", Locale("id", "ID"))

private fun dayLabel(timestamp: Long): String {
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val key = dayKeyFormat.format(Date(timestamp))
    return when (key) {
        dayKeyFormat.format(today.time) -> "Hari ini"
        dayKeyFormat.format(yesterday.time) -> "Kemarin"
        else -> dayLabelFormat.format(Date(timestamp))
    }
}

@Composable
fun HistoryScreen(
    history: ScanHistory,
    profile: AllergyProfile,
    onStartScan: () -> Unit,
    onImmersiveChange: (Boolean) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    var selected by remember { mutableStateOf<ScanResult?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    val current = selected

    BackHandler(enabled = current != null) { selected = null }

    LaunchedEffect(current != null) {
        onImmersiveChange(current != null)
    }

    if (current != null) {
        ResultScreen(
            result = current,
            modifier = modifier,
            onBack = { selected = null },
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        FoodScanHeader(
            title = "Riwayat",
            subtitle = if (history.items.isEmpty()) "Belum ada rekaman" else "${history.items.size} pindaian tersimpan",
            onBack = onBack,
            action = {
                if (history.items.isNotEmpty()) {
                    FoodScanButton(
                        text = "Hapus",
                        onClick = { showClearDialog = true },
                        isSecondary = true
                    )
                }
            }
        )

        if (history.items.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                FoodScanCard(
                    modifier = Modifier.fillMaxWidth(),
                    shapeRadius = 24.dp,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(32.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(colors.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Text(
                            text = "Belum Ada Riwayat",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "Setiap label atau barcode yang kamu pindai akan tersimpan di sini.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center
                        )

                        FoodScanButton(
                            text = "Mulai Pindai",
                            onClick = onStartScan,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        } else {
            val groups = history.items.groupBy { dayLabel(it.timestamp) }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                groups.forEach { (label, scans) ->
                    item {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.textMuted,
                            modifier = Modifier.padding(top = 8.dp, bottom = 0.dp)
                        )
                    }
                    items(scans) { scan ->
                        HistoryCard(scan = scan, onClick = { selected = scan })
                    }
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Hapus semua riwayat?") },
            text = { Text("${history.items.size} pindaian akan dihapus permanen dari perangkat.") },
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
private fun HistoryCard(
    scan: ScanResult,
    onClick: () -> Unit,
) {
    val colors = FoodScanTheme.colors
    val noData = !scan.hasIngredients && scan.matches.isEmpty()
    val title = scan.productName ?: when (scan.source) {
        ScanSource.OPEN_FOOD_FACTS -> "Produk Barcode"
        ScanSource.LABEL -> "Pindai Label"
    }
    val summary = when {
        noData -> "Data komposisi belum tersedia"
        scan.matches.isEmpty() -> "Tidak ada bahan mencurigakan"
        else -> scan.matches.joinToString(", ") { it.displayName }
    }

    FoodScanCard(
        modifier = Modifier.fillMaxWidth(),
        shapeRadius = 18.dp,
        backgroundColor = colors.surface,
        borderColor = if (scan.hasWarning) colors.allergen.copy(alpha = 0.35f) else colors.border,
        onClick = onClick,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            scan.hasWarning -> colors.allergenBg
                            noData -> colors.surfaceVariant
                            else -> colors.primaryContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (scan.hasWarning) {
                    Icon(
                        imageVector = Icons.Filled.Warning,
                        contentDescription = null,
                        tint = colors.allergen,
                        modifier = Modifier.size(20.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(if (noData) colors.textMuted else colors.primary)
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = timeFormat.format(Date(scan.timestamp)),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                }
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                when {
                    scan.hasWarning -> FoodScanBadge(
                        text = "Perlu Perhatian",
                        accentColor = colors.allergen,
                        backgroundColor = colors.allergenBg,
                        borderColor = colors.allergenBorder,
                        showDot = false
                    )
                    noData -> FoodScanBadge(
                        text = "Data Belum Lengkap",
                        accentColor = colors.textMuted,
                        backgroundColor = colors.surfaceVariant,
                        borderColor = colors.border,
                        showDot = false
                    )
                    else -> FoodScanBadge(
                        text = "Tidak Ada Peringatan",
                        accentColor = colors.primary,
                        backgroundColor = colors.primaryContainer,
                        borderColor = colors.safeBorder,
                        showDot = false
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))
            ChevronRightIcon(tint = colors.textMuted, modifier = Modifier.size(16.dp))
        }
    }
}
