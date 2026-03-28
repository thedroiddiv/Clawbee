package com.thedroiddiv.clawbee.di

import com.thedroiddiv.clawbee.ui.viewmodel.ChatViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.FileBrowserViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.FileViewerViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.OnboardingViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.RepoListViewModel
import com.thedroiddiv.clawbee.ui.viewmodel.SettingsViewModel
import org.koin.compose.viewmodel.dsl.viewModel
import org.koin.dsl.module

val viewModelModule = module {
    viewModel { OnboardingViewModel(get(), get()) }
    viewModel { SettingsViewModel(get(), get()) }
    viewModel { RepoListViewModel(get(), get(), get(), get()) }
    viewModel { (repoId: String, branchName: String) ->
        FileBrowserViewModel(repoId, branchName, get())
    }
    viewModel { (repoId: String, branchName: String, filePath: String) ->
        FileViewerViewModel(repoId, branchName, filePath, get())
    }
    viewModel { (repoId: String, branchName: String) ->
        ChatViewModel(repoId, branchName, get(), get(), get())
    }
}
