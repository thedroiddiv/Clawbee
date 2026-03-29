package com.thedroiddiv.clawbee.shared.data.secure

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.thedroiddiv.clawbee.shared.androidApplicationContext
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import androidx.core.content.edit

private const val KEYSTORE_ALIAS = "clawbee_key"
private const val ANDROID_KEYSTORE = "AndroidKeyStore"
private const val AES_GCM_NO_PADDING = "AES/GCM/NoPadding"
private const val PREFS_NAME = "clawbee_secure_prefs"
private const val IV_SUFFIX = "_iv"

class AndroidSecureStorage(private val context: Context) : SecureStorage {

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).also { it.load(null) }
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKey(): SecretKey {
        if (!keyStore.containsAlias(KEYSTORE_ALIAS)) {
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
            keyGenerator.init(
                KeyGenParameterSpec.Builder(KEYSTORE_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .build()
            )
            keyGenerator.generateKey()
        }
        return (keyStore.getEntry(KEYSTORE_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
    }

    override fun getString(key: String): String? {
        val encrypted = prefs.getString(key, null) ?: return null
        val iv = Base64.decode(prefs.getString("$key$IV_SUFFIX", null) ?: return null, Base64.DEFAULT)
        return try {
            val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(Base64.decode(encrypted, Base64.DEFAULT)))
        } catch (_: Exception) {
            null
        }
    }

    override fun putString(key: String, value: String) {
        val cipher = Cipher.getInstance(AES_GCM_NO_PADDING)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = Base64.encodeToString(cipher.doFinal(value.toByteArray()), Base64.DEFAULT)
        val iv = Base64.encodeToString(cipher.iv, Base64.DEFAULT)
        prefs.edit { putString(key, encrypted).putString("$key$IV_SUFFIX", iv) }
    }

    override fun remove(key: String) {
        prefs.edit { remove(key).remove("$key$IV_SUFFIX") }
    }

    override fun clear() {
        prefs.edit { clear() }
    }
}

actual fun createSecureStorage(): SecureStorage = AndroidSecureStorage(androidApplicationContext)
