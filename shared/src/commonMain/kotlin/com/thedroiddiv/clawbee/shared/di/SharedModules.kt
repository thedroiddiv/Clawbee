package com.thedroiddiv.clawbee.shared.di

import com.thedroiddiv.clawbee.shared.data.secure.createSecureStorage
import com.thedroiddiv.clawbee.shared.db.createDatabase
import com.thedroiddiv.clawbee.shared.db.createSqlDriver
import com.thedroiddiv.clawbee.shared.network.createKtorClient
import org.koin.dsl.module

val networkModule = module {
    single { createKtorClient() }
}

val databaseModule = module {
    single { createSqlDriver() }
    single { createDatabase(get()) }
}

val secureStorageModule = module {
    single { createSecureStorage() }
}

val sharedModules = listOf(networkModule, databaseModule, secureStorageModule)
