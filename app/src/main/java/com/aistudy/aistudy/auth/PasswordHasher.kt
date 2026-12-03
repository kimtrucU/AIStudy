package com.aistudy.aistudy.auth

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 310_000
    private const val SALT_BYTES = 16
    private const val KEY_BITS = 256
    private const val PREFIX_PBKDF2 = "pbkdf2"
    private const val PREFIX_SHA256 = "sha256"

    private val random = SecureRandom()

    fun hash(plainPassword: String): String {
        val salt = ByteArray(SALT_BYTES)
        random.nextBytes(salt)
        val derived = pbkdf2(plainPassword, salt, ITERATIONS, KEY_BITS)
        val encoder = Base64.getEncoder()
        return "$PREFIX_PBKDF2$$ITERATIONS$${encoder.encodeToString(salt)}$${encoder.encodeToString(derived)}"
    }

    fun verify(plainPassword: String, stored: String?): Boolean {
        if (stored.isNullOrEmpty()) {
            return false
        }
        val parts = stored.split("$")
        if (parts.size == 4 && parts[0] == PREFIX_PBKDF2) {
            val iterations = parts[1].toIntOrNull() ?: return false
            if (iterations <= 0) return false
            return try {
                val decoder = Base64.getDecoder()
                val salt = decoder.decode(parts[2])
                val expectedHash = decoder.decode(parts[3])
                if (expectedHash.isEmpty()) return false
                val actualHash = pbkdf2(plainPassword, salt, iterations, expectedHash.size * 8)
                MessageDigest.isEqual(actualHash, expectedHash)
            } catch (_: IllegalArgumentException) {
                false
            }
        }
        if (parts.size == 3 && parts[0] == PREFIX_SHA256) {
            return verifyLegacySaltedSha256(plainPassword, parts[1], parts[2])
        }
        if (isHexSha256(stored)) {
            val expectedBytes = hexToBytes(stored) ?: return false
            val actualBytes = MessageDigest.getInstance("SHA-256")
                .digest(plainPassword.toByteArray(Charsets.UTF_8))
            return MessageDigest.isEqual(actualBytes, expectedBytes)
        }
        // Reject plain-text passwords
        return false
    }

    fun matches(plainPassword: String, stored: String?): Boolean {
        return verify(plainPassword, stored)
    }

    fun needsRehash(stored: String?): Boolean {
        if (stored.isNullOrEmpty()) {
            return true
        }
        val parts = stored.split("$")
        if (parts.size != 4 || parts[0] != PREFIX_PBKDF2) {
            return true
        }
        val iterations = parts[1].toIntOrNull() ?: return true
        return iterations < ITERATIONS
    }

    private fun pbkdf2(password: String, salt: ByteArray, iterations: Int, keyBits: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, keyBits)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun verifyLegacySaltedSha256(
        plainPassword: String,
        saltPart: String,
        hashPart: String
    ): Boolean {
        val expectedBytes = decodeHashBytes(hashPart) ?: return false
        val digest = MessageDigest.getInstance("SHA-256")
        val saltPlusPass = digest.digest((saltPart + plainPassword).toByteArray(Charsets.UTF_8))
        if (MessageDigest.isEqual(saltPlusPass, expectedBytes)) {
            return true
        }
        digest.reset()
        val passPlusSalt = digest.digest((plainPassword + saltPart).toByteArray(Charsets.UTF_8))
        return MessageDigest.isEqual(passPlusSalt, expectedBytes)
    }

    private fun decodeHashBytes(value: String): ByteArray? {
        if (isHexSha256(value)) {
            return hexToBytes(value)
        }
        return try {
            Base64.getDecoder().decode(value)
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun isHexSha256(value: String): Boolean {
        if (value.length != 64) return false
        return value.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    }

    private fun hexToBytes(hex: String): ByteArray? {
        if (hex.length % 2 != 0) return null
        return try {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        } catch (_: NumberFormatException) {
            null
        }
    }
}
