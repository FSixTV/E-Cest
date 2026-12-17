package com.ecest.app.security

import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays

/**
 * Cryptographic password hashing utility using SHA-256 with per-user random salt.
 * Avoids keeping plaintext secrets in memory longer than necessary.
 */
object PasswordHasher {

    private val secureRandom = SecureRandom()

    fun generateSalt(byteLength: Int = 16): String {
        val bytes = ByteArray(byteLength)
        secureRandom.nextBytes(bytes)
        return bytes.toHexString()
    }

    fun hashPassword(password: CharArray, salt: String): String {
        val passwordBytes = charsToUtf8Bytes(password)
        val saltBytes = salt.toByteArray(StandardCharsets.UTF_8)
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            digest.update(saltBytes)
            digest.update(':'.code.toByte())
            digest.update(passwordBytes)
            digest.digest().toHexString()
        } finally {
            Arrays.fill(passwordBytes, 0.toByte())
        }
    }

    fun verifyPassword(input: CharArray, salt: String, expectedHash: String): Boolean {
        val computed = hashPassword(input, salt)
        return constantTimeEquals(computed, expectedHash)
    }

    private fun charsToUtf8Bytes(chars: CharArray): ByteArray {
        val charBuffer = CharBuffer.wrap(chars)
        val byteBuffer: ByteBuffer = StandardCharsets.UTF_8.encode(charBuffer)
        val bytes = ByteArray(byteBuffer.remaining())
        byteBuffer.get(bytes)
        if (byteBuffer.hasArray()) {
            Arrays.fill(byteBuffer.array(), 0.toByte())
        }
        return bytes
    }

    private fun constantTimeEquals(a: String, b: String): Boolean {
        val aBytes = a.toByteArray(StandardCharsets.UTF_8)
        val bBytes = b.toByteArray(StandardCharsets.UTF_8)
        return MessageDigest.isEqual(aBytes, bBytes)
    }

    private fun ByteArray.toHexString(): String =
        joinToString(separator = "") { byte -> "%02x".format(byte) }
}
