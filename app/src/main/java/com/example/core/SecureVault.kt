package com.example.core

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import kotlin.math.min

data class PinHashRecord(
    val hashBase64: String,
    val saltBase64: String,
    val iterations: Int = DEFAULT_PBKDF2_ITERATIONS,
) {
    fun serialize(): String = "$iterations:$saltBase64:$hashBase64"

    companion object {
        const val DEFAULT_PBKDF2_ITERATIONS = 120_000

        fun parse(serialized: String): PinHashRecord? {
            val parts = serialized.split(':')
            if (parts.size != 3) return null
            val iterations = parts[0].toIntOrNull() ?: return null
            return PinHashRecord(hashBase64 = parts[2], saltBase64 = parts[1], iterations = iterations)
        }
    }
}

/**
 * Hardware-backed Android Keystore AES-256-GCM vault + PBKDF2-HMAC-SHA256 PIN verification.
 * Zero plaintext PINs or sensitive secrets are ever written to disk.
 */
object SecureVault {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val MASTER_KEY_ALIAS = "i2p_browser_master_aes_key"
    private const val AES_GCM_TRANSFORM = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    @Volatile
    private var ephemeralSessionKey: ByteArray? = generateRandomBytes(32)

    fun sessionNoiseSeed(): Int {
        val key = ephemeralSessionKey ?: generateRandomBytes(32).also { ephemeralSessionKey = it }
        return ((key[0].toInt() and 0xFF) shl 8) or (key[1].toInt() and 0xFF)
    }

    fun rotateAndWipeMemoryKeys() {
        ephemeralSessionKey?.fill(0)
        ephemeralSessionKey = generateRandomBytes(32)
    }

    fun hashPin(pin: String): PinHashRecord {
        val salt = generateRandomBytes(SALT_BYTES)
        val hash = pbkdf2(pin.toCharArray(), salt, PinHashRecord.DEFAULT_PBKDF2_ITERATIONS)
        return PinHashRecord(
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            iterations = PinHashRecord.DEFAULT_PBKDF2_ITERATIONS,
        )
    }

    fun verifyPin(pin: String, stored: PinHashRecord): Boolean {
        val salt = runCatching { Base64.decode(stored.saltBase64, Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(stored.hashBase64, Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = pbkdf2(pin.toCharArray(), salt, stored.iterations)
        val match = MessageDigest.isEqual(expected, actual)
        actual.fill(0)
        return match
    }

    /**
     * Progressive lockout backoff in milliseconds after consecutive failed PIN attempts.
     */
    fun lockoutDurationMs(failedAttempts: Int): Long {
        if (failedAttempts < 3) return 0L
        val step = failedAttempts - 3
        val seconds = when (step) {
            0 -> 15L
            1 -> 30L
            2 -> 60L
            3 -> 300L
            else -> min(1800L, 300L * (1L shl min(step - 3, 3)))
        }
        return seconds * 1000L
    }

    fun encryptToBase64(plaintext: String): String {
        val key = getOrCreateMasterKey() ?: return ""
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decryptFromBase64(encoded: String): String? {
        if (encoded.isBlank()) return null
        return runCatching {
            val key = getOrCreateMasterKey() ?: return null
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return null
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val ciphertext = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORM)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        }.getOrNull()
    }

    private fun getOrCreateMasterKey(): SecretKey? {
        return runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getKey(MASTER_KEY_ALIAS, null) as? SecretKey
            if (existing != null) return existing
            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            keyGen.init(
                KeyGenParameterSpec.Builder(
                    MASTER_KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
            keyGen.generateKey()
        }.getOrNull()
    }

    private fun pbkdf2(password: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password, salt, iterations, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGO)
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun generateRandomBytes(size: Int): ByteArray {
        val out = ByteArray(size)
        SecureRandom().nextBytes(out)
        return out
    }
}
