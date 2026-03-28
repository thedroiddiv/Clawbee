package com.thedroiddiv.clawbee.shared.di

import org.koin.core.context.startKoin
import org.koin.core.module.Module

fun initKoinDesktop(extraModules: List<Module> = emptyList()) {
    startKoin {
        modules(sharedModules + extraModules)
    }
}
