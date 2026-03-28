package com.thedroiddiv.clawbee.shared.di

import com.thedroiddiv.clawbee.shared.data.auth.AuthRepositoryImpl
import com.thedroiddiv.clawbee.shared.data.auth.CredentialValidator
import com.thedroiddiv.clawbee.shared.data.chat.ChatRepositoryImpl
import com.thedroiddiv.clawbee.shared.data.chat.ContextBuilder
import com.thedroiddiv.clawbee.shared.data.claude.ClaudeApiClient
import com.thedroiddiv.clawbee.shared.data.db.BranchDao
import com.thedroiddiv.clawbee.shared.data.db.ChatDao
import com.thedroiddiv.clawbee.shared.data.db.ETagDao
import com.thedroiddiv.clawbee.shared.data.db.FileDao
import com.thedroiddiv.clawbee.shared.data.db.RepoDao
import com.thedroiddiv.clawbee.shared.data.github.GitHubApiClient
import com.thedroiddiv.clawbee.shared.data.repo.RepoRepositoryImpl
import com.thedroiddiv.clawbee.shared.data.secure.createSecureStorage
import com.thedroiddiv.clawbee.shared.db.createDatabase
import com.thedroiddiv.clawbee.shared.db.createSqlDriver
import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import com.thedroiddiv.clawbee.shared.domain.chat.ChatRepository
import com.thedroiddiv.clawbee.shared.domain.repo.DetectForcePushUseCase
import com.thedroiddiv.clawbee.shared.domain.repo.RepoRepository
import com.thedroiddiv.clawbee.shared.domain.repo.SyncBranchUseCase
import com.thedroiddiv.clawbee.shared.network.NetworkMonitor
import com.thedroiddiv.clawbee.shared.network.createKtorClient
import com.thedroiddiv.clawbee.shared.network.createNetworkMonitor
import org.koin.dsl.module

val networkModule = module {
    single { createKtorClient() }
    single { CredentialValidator(get()) }
    single { GitHubApiClient(get(), get(), get()) }
    single { ClaudeApiClient(get(), get()) }
    single { createNetworkMonitor() }
}

val databaseModule = module {
    single { createSqlDriver() }
    single { createDatabase(get()) }
    single { RepoDao(get()) }
    single { BranchDao(get()) }
    single { FileDao(get()) }
    single { ChatDao(get()) }
    single { ETagDao(get()) }
}

val secureStorageModule = module {
    single { createSecureStorage() }
}

val authModule = module {
    single<AuthRepository> { AuthRepositoryImpl(get()) }
}

val repoModule = module {
    single<RepoRepository> { RepoRepositoryImpl(get(), get(), get(), get()) }
    single { DetectForcePushUseCase(get()) }
    single { SyncBranchUseCase(get(), get(), get()) }
}

val chatModule = module {
    single { ContextBuilder() }
    single<ChatRepository> { ChatRepositoryImpl(get(), get(), get(), get()) }
}

val sharedModules = listOf(networkModule, databaseModule, secureStorageModule, authModule, repoModule, chatModule)
