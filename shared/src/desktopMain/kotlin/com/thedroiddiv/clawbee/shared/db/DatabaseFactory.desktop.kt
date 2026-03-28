package com.thedroiddiv.clawbee.shared.db

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import java.io.File

actual fun createSqlDriver(): SqlDriver {
    val dbPath = File(System.getProperty("user.home"), ".clawbee/clawbee.db")
    dbPath.parentFile?.mkdirs()
    val driver = JdbcSqliteDriver("jdbc:sqlite:${dbPath.absolutePath}")
    ClawbeeDatabase.Schema.create(driver)
    return driver
}
