package com.lumina.weather.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lumina.weather.WeatherUiState
import com.lumina.weather.WeatherViewModel
import com.lumina.weather.core.model.GlassLevel
import com.lumina.weather.core.model.MotionLevel
import com.lumina.weather.core.model.ThemeMode
import com.lumina.weather.di.AppContainer
import com.lumina.weather.ui.cities.CitiesScreen
import com.lumina.weather.ui.components.GlassNavBar
import com.lumina.weather.ui.home.HomeScreen
import com.lumina.weather.ui.search.SearchSheet
import com.lumina.weather.ui.settings.SettingsScreen
import com.lumina.weather.ui.theme.LocalGlassStyle
import com.lumina.weather.ui.theme.LuminaTheme
import com.lumina.weather.ui.theme.skyPalette
import com.lumina.weather.ui.trends.TrendsScreen
import com.lumina.weather.ui.update.UpdateHost
import java.time.LocalTime

enum class AppTab(val label: String) {
    Weather("天气"),
    Cities("城市"),
    Trends("趋势"),
    Setting("我的")
}

@Composable
fun AppRoot(container: AppContainer) {
    val vm: WeatherViewModel = viewModel(factory = WeatherViewModel.factory(container))
    val settings by vm.settings.collectAsStateWithLifecycle()
    val themePack by vm.themePack.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val bundle = (state as? WeatherUiState.Content)?.bundle
    val code = bundle?.current?.weatherCode ?: 0
    val isDay = bundle?.current?.isDay ?: (LocalTime.now().hour in 6..18)
    val palette = skyPalette(code, isDay, dark)
    var tabName by rememberSaveable { mutableStateOf(AppTab.Weather.name) }
    val tab = runCatching { AppTab.valueOf(tabName) }.getOrDefault(AppTab.Weather)
    var showSearch by rememberSaveable { mutableStateOf(false) }

    LuminaTheme(darkTheme = dark, themePack = themePack) {
        val glass = LocalGlassStyle.current
        CompositionLocalProvider(
            LocalGlassStyle provides glass.copy(
                enabled = settings.glassLevel != GlassLevel.OFF
            )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                com.lumina.weather.ui.components.SkyCanvas(
                    palette = palette,
                    code = code,
                    isDay = isDay,
                    motionScale = if (settings.motionLevel == MotionLevel.FULL) 1f else 0f,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = if (dark) 0.18f else 0.02f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val direction = targetState.ordinal - initialState.ordinal
                        (fadeIn(tween(260)) + slideInHorizontally(tween(360)) { if (direction >= 0) it / 7 else -it / 7 })
                            .togetherWith(
                                fadeOut(tween(160)) + slideOutHorizontally(tween(280)) {
                                    if (direction >= 0) -it / 9 else it / 9
                                }
                            )
                    },
                    label = "tab",
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) { target ->
                    when (target) {
                        AppTab.Weather -> HomeScreen(
                            viewModel = vm,
                            onOpenSearch = { showSearch = true },
                            onOpenSettings = { tabName = AppTab.Setting.name }
                        )
                        AppTab.Cities -> CitiesScreen(
                            viewModel = vm,
                            onOpenSearch = { showSearch = true },
                            onOpenWeather = { tabName = AppTab.Weather.name }
                        )
                        AppTab.Trends -> TrendsScreen(vm)
                        AppTab.Setting -> SettingsScreen(
                            viewModel = vm,
                            onOpenSearch = { showSearch = true },
                            onOpenCities = { tabName = AppTab.Cities.name }
                        )
                    }
                }
                GlassNavBar(
                    selected = tab,
                    onSelect = { tabName = it.name },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
                if (showSearch) {
                    SearchSheet(
                        viewModel = vm,
                        onDismiss = {
                            showSearch = false
                            vm.clearSearch()
                        },
                        onSelected = {
                            showSearch = false
                            vm.clearSearch()
                            tabName = AppTab.Weather.name
                        }
                    )
                }
                UpdateHost(viewModel = vm)
            }
        }
    }
}
