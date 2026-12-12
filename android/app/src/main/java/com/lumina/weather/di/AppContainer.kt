package com.lumina.weather.di

import android.content.Context
import com.lumina.weather.core.location.LocationProvider
import com.lumina.weather.core.repo.SettingsRepository
import com.lumina.weather.core.repo.WeatherRepository
import com.lumina.weather.core.update.ThemeRepository
import com.lumina.weather.core.update.UpdateManager

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    val settings = SettingsRepository(appContext)
    val weather = WeatherRepository(appContext)
    val location = LocationProvider(appContext)
    val update = UpdateManager(appContext)
    val theme = ThemeRepository(appContext)
}
