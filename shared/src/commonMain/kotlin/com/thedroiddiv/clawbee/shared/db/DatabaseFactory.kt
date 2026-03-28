package com.thedroiddiv.clawbee.shared.db

import app.cash.sqldelight.db.SqlDriver
import com.thedroiddiv.clawbee.shared.db.ClawbeeDatabase

expect fun createSqlDriver(): SqlDriver

fun createDatabase(driver: SqlDriver): ClawbeeDatabase = ClawbeeDatabase(driver)
