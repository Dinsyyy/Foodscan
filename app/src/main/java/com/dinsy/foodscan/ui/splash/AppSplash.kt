package com.dinsy.foodscan.ui.splash

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.dinsy.foodscan.R
import kotlinx.coroutines.delay

private val SplashInk = Color(0xFF0F1411)
private val SplashMuted = Color(0xFFB8C1B8)

@Composable
fun AppSplash(onFinished: () -> Unit) {
    LaunchedEffect(Unit) {
        delay(850)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SplashInk),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(horizontal = 32.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.logo_foodscan),
                contentDescription = "Logo FoodScan",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .width(280.dp)
                    .height(280.dp),
            )
            Text(
                text = "Pindai komposisi. Kenali risiko.",
                style = MaterialTheme.typography.bodyLarge,
                color = SplashMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}
