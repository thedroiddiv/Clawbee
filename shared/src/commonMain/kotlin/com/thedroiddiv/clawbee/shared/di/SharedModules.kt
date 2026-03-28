package com.thedroiddiv.clawbee.shared.di

import com.thedroiddiv.clawbee.shared.data.auth.AuthRepositoryImpl
import com.thedroiddiv.clawbee.shared.data.auth.CredentialValidator
import com.thedroiddiv.clawbee.shared.data.secure.createSecureStorage
import com.thedroiddiv.clawbee.shared.db.createDatabase
import com.thedroiddiv.clawbee.shared.db.createSqlDriver
import com.thedroiddiv.clawbee.shared.domain.auth.AuthRepository
import com.thedroiddiv.clawbee.shared.network.createKtorClient
import org.koin.dsl.module

val networkModule = module {
    single { createKtorClient() }
    single { CredentialValidator(get()) }
}

val databaseModule = module {
    single { createSqlDriver() }
    single { createDatabase(get()) }
}

val secureStorageModule = module {
    single { createSecureStorage() }
}

val authModule = module {
    single<AuthRepository> { AuthRepositoryImpl(get()) }
}

val sharedModules = listOf(networkModule, databaseModule, secureStorageModule, authModule)
