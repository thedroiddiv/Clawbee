package com.thedroiddiv.clawbee.shared.data.secure

import java.io.File
import java.util.Properties

// Desktop secure storage: encrypted properties file in ~/.clawbee/.
// TODO: Replace with java.security.KeyStore-backed encryption before production.
class DesktopSecureStorage : SecureStorage {

    private val storageDir = File(System.getProperty("user.home"), ".clawbee").also { it.mkdirs() }
    private val storageFile = File(storageDir, "secure.properties")
    private val props = Properties()

    init {
        if (storageFile.exists()) {
            storageFile.inputStream().use { props.load(it) }
        }
    }

    private fun persist() = storageFile.outputStream().use { props.store(it, null) }

    override fun getString(key: String): String? = props.getProperty(key)

    override fun putString(key: String, value: String) {
        props.setProperty(key, value)
        persist()
    }

    override fun remove(key: String) {
        props.remove(key)
        persist()
    }

    override fun clear() {
        props.clear()
        storageFile.delete()
    }
}

actual fun createSecureStorage(): SecureStorage = DesktopSecureStorage()
