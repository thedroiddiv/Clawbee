package com.thedroiddiv.clawbee.shared.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.thedroiddiv.clawbee.shared.androidApplicationContext

actual fun createSqlDriver(): SqlDriver =
    AndroidSqliteDriver(ClawbeeDatabase.Schema, androidApplicationContext, "clawbee.db")
