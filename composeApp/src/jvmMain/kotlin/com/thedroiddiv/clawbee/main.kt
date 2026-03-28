package com.thedroiddiv.clawbee

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.thedroiddiv.clawbee.di.viewModelModule
import com.thedroiddiv.clawbee.shared.di.initKoinDesktop
import org.koin.compose.KoinContext

fun main() = application {
    initKoinDesktop(extraModules = listOf(viewModelModule))
    Window(
        onCloseRequest = ::exitApplication,
        title = "Clawbee",
    ) {
        KoinContext {
            App()
        }
    }
}
