package com.personal.candadoweb.data

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// Se guarda solo el hash con sal, nunca la contraseña (obvias razones).
class PasswordStore(context: Context) {
    private val prefs = context.getSharedPreferences("password", Context.MODE_PRIVATE)

    fun exists() = prefs.contains("hash")

    fun save(value: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        prefs.edit().putString("salt", encode(salt)).putString("hash", encode(hash(value, salt))).apply()
    }

    fun matches(value: String): Boolean {
        val salt = decode("salt")
        return MessageDigest.isEqual(hash(value, salt), decode("hash"))
    }

    private fun hash(value: String, salt: ByteArray) = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(value.toCharArray(), salt, 60_000, 256)).encoded

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(key: String) = Base64.decode(prefs.getString(key, ""), Base64.NO_WRAP)
}
