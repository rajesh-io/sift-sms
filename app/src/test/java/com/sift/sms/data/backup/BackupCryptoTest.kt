package com.sift.sms.data.backup

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = android.app.Application::class)
class BackupCryptoTest {

    @Test
    fun `encrypts and decrypts backup round-trip without leaking plaintext`() {
        val plaintext = """{"format":"sift-sms-backup","schemaVersion":1,"secret":"OTP 482913 HDFC"}"""
        val passphrase = "correct-horse-battery"

        val encrypted = BackupCrypto.encrypt(plaintext, passphrase)

        assertThat(BackupCrypto.isEncryptedBackup(encrypted)).isTrue()
        assertThat(BackupCrypto.isEncryptedBackup(plaintext)).isFalse()
        assertThat(encrypted).doesNotContain("482913")
        assertThat(encrypted).doesNotContain("HDFC")

        val decrypted = BackupCrypto.decrypt(encrypted, passphrase)
        assertThat(decrypted).isEqualTo(plaintext)
    }

    @Test(expected = SecurityException::class)
    fun `rejects wrong passphrase`() {
        val encrypted = BackupCrypto.encrypt("""{"msg":"private"}""", "right-pass-123")
        BackupCrypto.decrypt(encrypted, "wrong-pass-456")
    }

    @Test(expected = SecurityException::class)
    fun `detects tampered ciphertext via GCM authentication tag`() {
        val encrypted = BackupCrypto.encrypt("""{"msg":"private"}""", "strong-pass-123")
        val root = org.json.JSONObject(encrypted)
        val originalCipher = java.util.Base64.getDecoder().decode(root.getString("ciphertext"))
        originalCipher[0] = (originalCipher[0].toInt() xor 0xFF).toByte()
        root.put("ciphertext", java.util.Base64.getEncoder().encodeToString(originalCipher))
        BackupCrypto.decrypt(root.toString(), "strong-pass-123")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects passphrase shorter than minimum length`() {
        BackupCrypto.encrypt("""{"msg":"private"}""", "123")
    }
}
