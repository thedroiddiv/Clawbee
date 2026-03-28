package com.thedroiddiv.clawbee.shared.data.secure

import platform.Foundation.NSUserDefaults

// TODO: Replace with proper iOS Keychain implementation before production.
// Using NSUserDefaults as a placeholder for the scaffold.
class IosSecureStorage : SecureStorage {

    private val defaults = NSUserDefaults.standardUserDefaults

    override fun getString(key: String): String? =
        defaults.stringForKey("clawbee_$key")

    override fun putString(key: String, value: String) {
        defaults.setObject(value, "clawbee_$key")
    }

    override fun remove(key: String) {
        defaults.removeObjectForKey("clawbee_$key")
    }

    override fun clear() {
        // NSUserDefaults does not support full clear easily; remove known keys
    }
}

actual fun createSecureStorage(): SecureStorage = IosSecureStorage()
