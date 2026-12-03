package com.aistudy.aistudy.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class PasswordHasherTest {

    @Test
    fun hashAndVerify_succeedsForCorrectPasswordAndFailsForWrong() {
        val stored = PasswordHasher.hash("secret123")

        assertTrue(stored.startsWith("pbkdf2$310000$"))
        assertEquals(4, stored.split("$").size)
        assertTrue(PasswordHasher.verify("secret123", stored))
        assertFalse(PasswordHasher.verify("wrongpass", stored))
        assertFalse(PasswordHasher.needsRehash(stored))
    }

    @Test
    fun hash_producesDifferentOutputsForSamePasswordDueToSalt() {
        val hash1 = PasswordHasher.hash("secret123")
        val hash2 = PasswordHasher.hash("secret123")

        assertNotEquals(hash1, hash2)
        assertTrue(PasswordHasher.verify("secret123", hash1))
        assertTrue(PasswordHasher.verify("secret123", hash2))
    }

    @Test
    fun verify_rejectsPlaintextAndSupportsLegacySha256WithNeedsRehash() {
        // Plain-text stored values must be rejected
        assertFalse(PasswordHasher.verify("legacy123", "legacy123"))
        assertFalse(PasswordHasher.verify("secret", null))
        assertFalse(PasswordHasher.verify("secret", ""))
        assertFalse(PasswordHasher.verify("secret", "not-a-valid-hash"))

        // Legacy bare 64-hex SHA-256
        val legacyBare = sha256Hex("legacy123")
        assertTrue(PasswordHasher.verify("legacy123", legacyBare))
        assertFalse(PasswordHasher.verify("wrong", legacyBare))
        assertTrue(PasswordHasher.needsRehash(legacyBare))

        // Legacy salted sha256$salt$hash
        val legacySalted = "sha256\$mysalt\$${sha256Hex("mysalt" + "legacy123")}"
        assertTrue(PasswordHasher.verify("legacy123", legacySalted))
        assertFalse(PasswordHasher.verify("wrong", legacySalted))
        assertTrue(PasswordHasher.needsRehash(legacySalted))
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}
