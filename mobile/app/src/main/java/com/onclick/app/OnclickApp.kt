package com.onclick.app

import android.app.Application
import com.onclick.app.di.AppContainer

class OnclickApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
