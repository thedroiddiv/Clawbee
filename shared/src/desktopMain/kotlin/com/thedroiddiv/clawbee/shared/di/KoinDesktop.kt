package com.thedroiddiv.clawbee.shared.di

import org.koin.core.context.startKoin

fun initKoinDesktop() {
    startKoin {
        modules(sharedModules)
    }
}
