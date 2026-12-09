package com.dinsy.foodscan.ui.guide

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dinsy.foodscan.ui.components.FoodScanHeader
import com.dinsy.foodscan.ui.theme.FoodScanTheme

@Composable
fun GuideScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FoodScanTheme.colors
    val context = LocalContext.current
    val markdown = remember {
        runCatching {
            context.assets.open("PANDUAN-PENGGUNAAN.md").bufferedReader().use { it.readText() }
        }.getOrElse { "# Panduan tidak ditemukan\nBerkas panduan tidak dapat dibaca." }
    }
    val blocks = remember(markdown) {
        parseGuideMarkdown(markdown).let { parsed ->
            if (parsed.firstOrNull()?.type == GuideBlockType.TITLE) parsed.drop(1) else parsed
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Box(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
            FoodScanHeader(
                title = "Panduan",
                subtitle = "Cara pakai FoodScan",
                onBack = onBack,
            )
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(blocks) { _, block ->
                GuideBlockView(block)
            }
        }
    }
}

@Composable
private fun GuideBlockView(block: GuideBlock) {
    val colors = FoodScanTheme.colors
    when (block.type) {
        GuideBlockType.TITLE -> Text(
            text = block.text,
            style = MaterialTheme.typography.headlineLarge,
            color = colors.textPrimary,
        )
        GuideBlockType.HEADING -> Text(
            text = block.text,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.primary,
            modifier = Modifier.padding(top = 12.dp),
        )
        GuideBlockType.SUBHEADING -> Text(
            text = block.text,
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(top = 6.dp),
        )
        GuideBlockType.BULLET -> Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = guideAnnotated(block.text),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
        }
        GuideBlockType.NUMBER -> Text(
            text = guideAnnotated(block.text),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(start = 4.dp),
        )
        GuideBlockType.PARAGRAPH -> Text(
            text = guideAnnotated(block.text),
            style = MaterialTheme.typography.bodyLarge,
            color = colors.textPrimary,
        )
        GuideBlockType.SPACER -> Spacer(modifier = Modifier.height(4.dp))
    }
}
