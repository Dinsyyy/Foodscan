package com.dinsy.foodscan

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Menu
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.dinsy.foodscan.data.AllergyProfile
import com.dinsy.foodscan.data.AppSettings
import com.dinsy.foodscan.data.ScanHistory
import com.dinsy.foodscan.data.ThemeMode
import com.dinsy.foodscan.data.remote.OpenFoodFacts
import com.dinsy.foodscan.ml.Dictionary
import com.dinsy.foodscan.ui.about.AboutScreen
import com.dinsy.foodscan.ui.components.BottomNavItem
import com.dinsy.foodscan.ui.components.FoodScanBottomBar
import com.dinsy.foodscan.ui.dictionary.DictionaryScreen
import com.dinsy.foodscan.ui.guide.GuideScreen
import com.dinsy.foodscan.ui.profile.ProfileScreen
import com.dinsy.foodscan.ui.scan.ScanScreen
import com.dinsy.foodscan.ui.settings.SettingsScreen
import com.dinsy.foodscan.ui.splash.AppSplash
import com.dinsy.foodscan.ui.theme.FoodScanTheme
import com.dinsy.foodscan.ui.theme.FoodscanTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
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

private enum class DetailScreen { PROFILE, GUIDE, ABOUT }

@Composable
private fun FoodScanApp(settings: AppSettings) {
    val context = LocalContext.current
    val history = ScanHistory
    val profile = remember { AllergyProfile(context) }
    var selectedTab by rememberSaveable { mutableIntStateOf(1) }
    var immersive by remember { mutableStateOf(false) }
    var detail by rememberSaveable { mutableStateOf<DetailScreen?>(null) }
    var showSplash by rememberSaveable { mutableStateOf(true) }
    var bottomBarHeightPx by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        BottomNavItem("Pindai", Icons.Filled.Search),
        BottomNavItem("Kamus", Icons.Filled.Menu),
        BottomNavItem("Setelan", Icons.Filled.Settings),
    )
    val density = LocalDensity.current
    val navInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val hideBar = immersive || detail != null
    val barHeight = if (bottomBarHeightPx > 0) {
        with(density) { bottomBarHeightPx.toDp() }
    } else {
        84.dp + navInset
    }
    val bottomPadding by animateDpAsState(
        targetValue = if (hideBar) 0.dp else barHeight,
        animationSpec = tween(220),
        label = "content_bottom_padding",
    )

    BackHandler(enabled = detail != null) { detail = null }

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
                    else -> SettingsScreen(
                        settings = settings,
                        history = history,
                        profile = profile,
                        onOpenProfile = { detail = DetailScreen.PROFILE },
                        onOpenGuide = { detail = DetailScreen.GUIDE },
                        onOpenAbout = { detail = DetailScreen.ABOUT },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            detail?.let { screen ->
                when (screen) {
                    DetailScreen.PROFILE -> ProfileScreen(
                        profile = profile,
                        onBack = { detail = null },
                        modifier = Modifier.fillMaxSize(),
                    )
                    DetailScreen.GUIDE -> GuideScreen(
                        onBack = { detail = null },
                        modifier = Modifier.fillMaxSize(),
                    )
                    DetailScreen.ABOUT -> AboutScreen(
                        onBack = { detail = null },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = !hideBar,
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
                    detail = null
                },
                modifier = Modifier.onGloballyPositioned {
                    bottomBarHeightPx = it.size.height
                },
            )
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(260)),
        ) {
            AppSplash(onFinished = { showSplash = false })
        }
    }
}
