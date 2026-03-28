package com.thedroiddiv.clawbee.navigation

import kotlinx.serialization.Serializable

sealed class AppRoute {
    @Serializable
    data object Onboarding : AppRoute()

    @Serializable
    data object RepoList : AppRoute()

    @Serializable
    data class Chat(val repoId: String, val branch: String) : AppRoute()

    @Serializable
    data class FileBrowser(val repoId: String, val branch: String) : AppRoute()

    @Serializable
    data class FileViewer(val repoId: String, val branch: String, val filePath: String) : AppRoute()

    @Serializable
    data object Settings : AppRoute()
}
