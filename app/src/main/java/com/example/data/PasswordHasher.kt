package com.example.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object PasswordHasher {
    private const val SALT_BYTES = 16

    fun hash(password: String): Pair<String, String> {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val saltEncoded = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashEncoded = computeHash(password, salt)
        return hashEncoded to saltEncoded
    }

    fun verify(password: String, expectedHash: String, saltEncoded: String): Boolean {
        if (expectedHash.isEmpty() || saltEncoded.isEmpty()) return false
        return try {
            val salt = Base64.decode(saltEncoded, Base64.NO_WRAP)
            val actualHash = computeHash(password, salt)
            MessageDigest.isEqual(actualHash.toByteArray(), expectedHash.toByteArray())
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun computeHash(password: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(password.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }
}
