package com.dinsy.foodscan.ui.about

import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.dinsy.foodscan.R
import com.dinsy.foodscan.domain.MatchCategory
import com.dinsy.foodscan.ml.Dictionary
import com.dinsy.foodscan.ui.components.FoodScanCard
import com.dinsy.foodscan.ui.components.FoodScanHeader
import com.dinsy.foodscan.ui.theme.FoodScanTheme

private val BrandInk = Color(0xFF0F1411)

@Composable
fun AboutScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    val context = LocalContext.current
    val packageInfo = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0)
        }.getOrNull()
    }
    val versionName = packageInfo?.versionName ?: "1.0"
    val versionCode = packageInfo?.let {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            it.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            it.versionCode.toLong()
        }
    } ?: 1L
    val allergenCount = remember {
        Dictionary.entries.count { it.category == MatchCategory.ALLERGEN }
    }
    val additiveCount = remember {
        Dictionary.entries.count { it.category == MatchCategory.ADDITIVE }
    }
    val hazardousCount = remember {
        Dictionary.entries.count { it.category == MatchCategory.HAZARDOUS }
    }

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
        FoodScanHeader(
            title = "Tentang",
            subtitle = "Informasi aplikasi dan data",
            onBack = onBack,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(BrandInk)
                .padding(vertical = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_foodscan),
                contentDescription = "Logo FoodScan",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(220.dp)
                    .height(220.dp),
            )
        }

        InfoCard("Aplikasi") {
            InfoLine("FoodScan")
            InfoLine("Versi $versionName ($versionCode)")
            InfoLine("Kamus bahan versi ${Dictionary.version}")
        }

        InfoCard("Kamus bahan") {
            InfoLine("$allergenCount alergen")
            InfoLine("$additiveCount aditif dan E-number")
            InfoLine("$hazardousCount zat berisiko")
        }

        InfoCard("Sumber data") {
            InfoLine("Data produk: Open Food Facts, lisensi ODbL.")
            InfoLine("https://world.openfoodfacts.org")
            InfoLine("Kamus lokal dikemas bersama aplikasi.")
        }

        InfoCard("Privasi") {
            InfoLine("OCR dan pencocokan bahan berjalan di perangkat.")
            InfoLine("Gambar label tidak diunggah ke server.")
            InfoLine("Riwayat pindai disimpan lokal di perangkat.")
        }

        InfoCard("Disclaimer") {
            InfoLine("FoodScan bukan alat medis.")
            InfoLine("Hasil mengikuti teks yang terbaca dari kemasan.")
            InfoLine("Bahan berbahaya tanpa label tidak dapat dideteksi tanpa uji laboratorium.")
        }

        InfoCard("Pengembang") {
            InfoLine("Dinsy")
            InfoLine("fudintoto@gmail.com")
            InfoLine("Proyek PPB2")
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun InfoCard(title: String, content: @Composable () -> Unit) {
    val colors = FoodScanTheme.colors
    FoodScanCard(
        modifier = Modifier.fillMaxWidth(),
        shapeRadius = 18.dp,
        contentPadding = PaddingValues(16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary,
            )
            content()
        }
    }
}

@Composable
private fun InfoLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = FoodScanTheme.colors.textSecondary,
    )
}
