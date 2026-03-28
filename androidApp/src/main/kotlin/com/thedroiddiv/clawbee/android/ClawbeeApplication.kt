package com.thedroiddiv.clawbee.android

import android.app.Application
import com.thedroiddiv.clawbee.di.viewModelModule
import com.thedroiddiv.clawbee.shared.di.initKoinAndroid

class ClawbeeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoinAndroid(this, extraModules = listOf(viewModelModule))
    }
}
