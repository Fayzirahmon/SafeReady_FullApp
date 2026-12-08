package com.swe401.safeready.data

import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Passwords are never saved as plain text. Each password gets a random salt and is hashed with SHA-256,
 * and the database stores "salt:hash". At login the typed password is hashed again with the same salt
 * and compared.
 */
object PasswordHasher {

    private const val SALT_BYTES = 16

    fun hash(password: String): String {
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }.toHex()
        return salt + ":" + sha256(salt + password)
    }

    fun verify(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return MessageDigest.isEqual(sha256(parts[0] + password).toByteArray(), parts[1].toByteArray())
    }

    private fun sha256(text: String): String =
        MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8)).toHex()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
