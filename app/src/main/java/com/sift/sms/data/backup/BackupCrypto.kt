package com.sift.sms.data.backup

import org.json.JSONObject
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based authenticated encryption for Sift SMS backups.
 *
 * Uses standard JVM/Android crypto with zero external dependencies:
 * - KDF: PBKDF2WithHmacSHA256 (120,000 iterations, 16-byte random salt)
 * - Cipher: AES/GCM/NoPadding (256-bit key, 12-byte random IV, 128-bit auth tag)
 *
 * Designed so encrypted backups remain readable across app versions, reinstalls,
 * and device migrations using only the user's passphrase.
 */
object BackupCrypto {
    const val ENCRYPTED_FORMAT_ID = "sift-sms-backup-encrypted"
    private const val ENVELOPE_VERSION = 1
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val CIPHER_ALGORITHM = "AES/GCM/NoPadding"
    private const val DEFAULT_ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    const val MIN_PASSPHRASE_LENGTH = 6

    private val secureRandom = SecureRandom()

    fun isEncryptedBackup(rawContent: String): Boolean =
        runCatching {
            JSONObject(rawContent).optString("format", "") == ENCRYPTED_FORMAT_ID
        }.getOrDefault(false)

    fun encrypt(plaintextJson: String, passphrase: String): String {
        require(passphrase.length >= MIN_PASSPHRASE_LENGTH) {
            "Passphrase must be at least $MIN_PASSPHRASE_LENGTH characters."
        }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { secureRandom.nextBytes(it) }
        val key = deriveKey(passphrase, salt, DEFAULT_ITERATIONS)

        val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextJson.toByteArray(Charsets.UTF_8))

        val encoder = Base64.getEncoder()
        return JSONObject().apply {
            put("format", ENCRYPTED_FORMAT_ID)
            put("version", ENVELOPE_VERSION)
            put("kdf", KDF_ALGORITHM)
            put("iterations", DEFAULT_ITERATIONS)
            put("salt", encoder.encodeToString(salt))
            put("cipher", CIPHER_ALGORITHM)
            put("iv", encoder.encodeToString(iv))
            put("ciphertext", encoder.encodeToString(ciphertext))
        }.toString(2)
    }

    fun decrypt(encryptedEnvelopeJson: String, passphrase: String): String {
        require(passphrase.isNotEmpty()) { "Passphrase is required." }

        val root = JSONObject(encryptedEnvelopeJson)
        val format = root.optString("format", "")
        require(format == ENCRYPTED_FORMAT_ID) {
            "Unrecognized encrypted backup format."
        }
        val iterations = root.optInt("iterations", DEFAULT_ITERATIONS).coerceAtLeast(10_000)
        val decoder = Base64.getDecoder()
        val salt = decoder.decode(root.getString("salt"))
        val iv = decoder.decode(root.getString("iv"))
        val ciphertext = decoder.decode(root.getString("ciphertext"))

        val key = deriveKey(passphrase, salt, iterations)
        val cipher = Cipher.getInstance(CIPHER_ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))

        return try {
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: AEADBadTagException) {
            throw SecurityException("Incorrect passphrase or corrupted backup file.")
        }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val chars = passphrase.toCharArray()
        return try {
            val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance(KDF_ALGORITHM)
            val keyBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(keyBytes, "AES")
        } finally {
            chars.fill('\u0000')
        }
    }
}
