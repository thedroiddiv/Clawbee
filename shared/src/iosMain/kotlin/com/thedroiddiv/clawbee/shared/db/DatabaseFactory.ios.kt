package com.thedroiddiv.clawbee.shared.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

actual fun createSqlDriver(): SqlDriver =
    NativeSqliteDriver(ClawbeeDatabase.Schema, "clawbee.db")
