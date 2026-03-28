package com.thedroiddiv.clawbee.di

import com.thedroiddiv.clawbee.ui.viewmodel.OnboardingViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.RepoListViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.SettingsViewModel
import org.koin.compose.viewmodel.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel { OnboardingViewModel(get(), get()) }
    viewModel { SettingsViewModel(get(), get()) }
    viewModel { RepoListViewModel(get()) }
}
