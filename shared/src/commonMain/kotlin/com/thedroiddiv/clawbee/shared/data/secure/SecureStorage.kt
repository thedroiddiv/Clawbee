package com.thedroiddiv.clawbee.shared.data.secure

interface SecureStorage {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
    fun clear()
}

expect fun createSecureStorage(): SecureStorage
