package com.geori.app

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Only authenticated ciphertext can restore an offline entitlement. */
internal class StaminaEntitlementCache(context: Context) {
    private val preferences = context.getSharedPreferences("play_stamina", Context.MODE_PRIVATE)
    private val keyAlias = "geori.stamina.v1"

    fun read(): Boolean {
        return try {
            val encoded = preferences.getString("verified_entitlement", null) ?: return false
            require(encoded.length <= 128)
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            require(bytes.size == 29)
            val key = keyStore().getKey(keyAlias, null) as? SecretKey ?: return false
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
            cipher.updateAAD(keyAlias.toByteArray(Charsets.UTF_8))
            cipher.doFinal(bytes.copyOfRange(12, bytes.size)).contentEquals(byteArrayOf(1))
        } catch (_: Exception) {
            preferences.edit().remove("verified_entitlement").remove("owned").apply()
            false
        }
    }

    fun write(owned: Boolean) {
        if (!owned) {
            preferences.edit().remove("verified_entitlement").remove("owned").apply()
            return
        }
        try {
            val key = keyStore().getKey(keyAlias, null) as? SecretKey
                ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
                    init(KeyGenParameterSpec.Builder(keyAlias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                        .setKeySize(256).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
                }.generateKey()
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher.updateAAD(keyAlias.toByteArray(Charsets.UTF_8))
            val bytes = cipher.iv + cipher.doFinal(byteArrayOf(1))
            preferences.edit().remove("owned")
                .putString("verified_entitlement", Base64.encodeToString(bytes, Base64.NO_WRAP)).apply()
        } catch (_: Exception) {
            preferences.edit().remove("verified_entitlement").remove("owned").apply()
        }
    }

    private fun keyStore() = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
}
