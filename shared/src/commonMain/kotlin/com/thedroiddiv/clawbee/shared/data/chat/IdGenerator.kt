package com.thedroiddiv.clawbee.shared.data.chat

import kotlin.random.Random

fun generateId(): String {
    val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
    return (1..32).map { chars[Random.nextInt(chars.length)] }.joinToString("")
}
