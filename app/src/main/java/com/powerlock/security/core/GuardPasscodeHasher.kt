package com.powerlock.security.core

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Salted PBKDF2-HMAC-SHA256 passcode verifier for PowerLock's IN-APP Guard UI only.
 * Never collects, reads, or stores Android's native lockscreen PIN/Pattern/Password.
 */
object GuardPasscodeHasher {

    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class PasscodeRecord(
        val saltBase64: String,
        val hashBase64: String
    )

    fun isValidFormat(passcode: String): Boolean {
        return passcode.length in 4..8 && passcode.all { it.isDigit() }
    }

    fun hash(passcode: String, salt: ByteArray = generateSalt()): PasscodeRecord {
        val spec = PBEKeySpec(passcode.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(ALGORITHM)
        val derived = factory.generateSecret(spec).encoded
        spec.clearPassword()
        val encoder = Base64.getEncoder()
        return PasscodeRecord(
            saltBase64 = encoder.encodeToString(salt),
            hashBase64 = encoder.encodeToString(derived)
        )
    }

    fun verify(passcode: String, saltBase64: String, expectedHashBase64: String): Boolean {
        if (saltBase64.isBlank() || expectedHashBase64.isBlank()) return false
        return runCatching {
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(saltBase64)
            val expected = decoder.decode(expectedHashBase64)
            val spec = PBEKeySpec(passcode.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            val actual = factory.generateSecret(spec).encoded
            spec.clearPassword()
            MessageDigest.isEqual(actual, expected)
        }.getOrDefault(false)
    }

    private fun generateSalt(): ByteArray {
        return ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
    }
}
