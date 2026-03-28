package com.thedroiddiv.clawbee.shared.di

import org.koin.core.context.startKoin

fun initKoinIos() {
    startKoin {
        modules(sharedModules)
    }
}
