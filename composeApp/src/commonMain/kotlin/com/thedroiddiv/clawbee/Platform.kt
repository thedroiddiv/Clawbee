package com.thedroiddiv.clawbee

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform