package com.yess.cvkahu

import android.app.Application
import com.yess.cvkahu.di.AppContainer

class KahuApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
