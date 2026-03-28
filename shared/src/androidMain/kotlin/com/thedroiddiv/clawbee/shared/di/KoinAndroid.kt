package com.thedroiddiv.clawbee.shared.di

import android.content.Context
import com.thedroiddiv.clawbee.shared.androidApplicationContext
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

fun initKoinAndroid(context: Context) {
    androidApplicationContext = context
    startKoin {
        androidContext(context)
        modules(sharedModules)
    }
}
