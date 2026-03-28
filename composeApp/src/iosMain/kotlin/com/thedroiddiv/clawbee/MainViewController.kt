package com.thedroiddiv.clawbee

import androidx.compose.ui.window.ComposeUIViewController
import com.thedroiddiv.clawbee.di.viewModelModule
import com.thedroiddiv.clawbee.shared.di.initKoinIos
import org.koin.compose.KoinContext

fun MainViewController() = ComposeUIViewController(
    configure = { initKoinIos(extraModules = listOf(viewModelModule)) }
) {
    KoinContext {
        App()
    }
}
