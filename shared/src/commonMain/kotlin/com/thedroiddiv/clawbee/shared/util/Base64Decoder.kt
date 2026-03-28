package com.thedroiddiv.clawbee.shared.util

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
fun decodeBase64Content(encoded: String): String {
    val cleaned = encoded.replace("\n", "").replace("\r", "").trim()
    return Base64.decode(cleaned).decodeToString()
}
