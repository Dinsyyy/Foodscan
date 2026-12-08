package com.dinsy.foodscan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.dinsy.foodscan.data.AllergyProfile
import com.dinsy.foodscan.data.AppSettings
import com.dinsy.foodscan.data.ScanHistory
import com.dinsy.foodscan.data.ThemeMode
import com.dinsy.foodscan.ml.Dictionary
import com.dinsy.foodscan.data.remote.OpenFoodFacts
import com.dinsy.foodscan.ui.components.BottomNavItem
import com.dinsy.foodscan.ui.components.FoodScanBottomBar
import com.dinsy.foodscan.ui.dictionary.DictionaryScreen
import com.dinsy.foodscan.ui.history.HistoryScreen
import com.dinsy.foodscan.ui.profile.ProfileScreen
import com.dinsy.foodscan.ui.scan.ScanScreen
import com.dinsy.foodscan.ui.settings.SettingsScreen
import com.dinsy.foodscan.ui.theme.FoodScanTheme
import com.dinsy.foodscan.ui.theme.FoodscanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ScanHistory.init(applicationContext)
        OpenFoodFacts.init(applicationContext)
        Dictionary.init(applicationContext)
        enableEdgeToEdge()
        setContent {
            val settings = remember { AppSettings(applicationContext) }
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            FoodscanTheme(darkTheme = darkTheme) {
                FoodScanApp(settings)
            }
        }
    }
}

@Composable
private fun FoodScanApp(settings: AppSettings) {
    val context = LocalContext.current
    val history = ScanHistory
    val profile = remember { AllergyProfile(context) }
    var selectedTab by rememberSaveable { mutableIntStateOf(1) }
    var immersive by remember { mutableStateOf(false) }
    val tabs = listOf(
        BottomNavItem("Pindai", Icons.Filled.Search),
        BottomNavItem("Kamus", Icons.Filled.Menu),
        BottomNavItem("Riwayat", Icons.Filled.DateRange),
        BottomNavItem("Profil", Icons.Filled.Person),
        BottomNavItem("Setelan", Icons.Filled.Settings),
    )
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPadding by animateDpAsState(
        targetValue = if (immersive) 0.dp else 92.dp + navInset,
        animationSpec = tween(220),
        label = "content_bottom_padding",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FoodScanTheme.colors.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = bottomPadding)
        ) {
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState > initialState
                    val enterOffset: (Int) -> Int = { height -> if (forward) height / 12 else -height / 12 }
                    val exitOffset: (Int) -> Int = { height -> if (forward) -height / 12 else height / 12 }
                    (fadeIn(tween(220)) + slideInVertically(tween(220), initialOffsetY = enterOffset)) togetherWith
                        (fadeOut(tween(160)) + slideOutVertically(tween(160), targetOffsetY = exitOffset))
                },
                label = "tab_content",
            ) { tab ->
                when (tab) {
                    0 -> ScanScreen(
                        history = history,
                        profile = profile,
                        onImmersiveChange = { immersive = it },
                        modifier = Modifier.fillMaxSize(),
                    )
                    1 -> DictionaryScreen(
                        modifier = Modifier.fillMaxSize(),
                    )
                    2 -> HistoryScreen(
                        history = history,
                        profile = profile,
                        onStartScan = { selectedTab = 0 },
                        onImmersiveChange = { immersive = it },
                        modifier = Modifier.fillMaxSize(),
                    )
                    3 -> ProfileScreen(
                        profile = profile,
                        modifier = Modifier.fillMaxSize(),
                    )
                    else -> SettingsScreen(
                        settings = settings,
                        history = history,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !immersive,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(tween(220)) { it } + fadeIn(tween(160)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(160)),
        ) {
            FoodScanBottomBar(
                items = tabs,
                selectedIndex = selectedTab,
                onItemSelected = {
                    selectedTab = it
                    immersive = false
                },
            )
        }
    }
}
