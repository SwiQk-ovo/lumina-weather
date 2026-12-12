package com.lumina.weather

import android.app.Application
import com.lumina.weather.di.AppContainer

class LuminaApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
