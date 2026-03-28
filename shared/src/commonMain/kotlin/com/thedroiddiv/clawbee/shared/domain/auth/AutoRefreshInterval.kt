package com.thedroiddiv.clawbee.shared.domain.auth

enum class AutoRefreshInterval(val displayName: String, val delayMs: Long?) {
    DISABLED("Off", null),
    FIVE_MIN("5 minutes", 5 * 60 * 1000L),
    FIFTEEN_MIN("15 minutes", 15 * 60 * 1000L),
    THIRTY_MIN("30 minutes", 30 * 60 * 1000L),
}
