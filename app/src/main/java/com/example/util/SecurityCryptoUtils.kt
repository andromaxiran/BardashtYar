package com.example.util

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object SecurityCryptoUtils {

    private const val SALT_LEN = 16
    private const val IV_LEN = 12
    private const val TAG_LEN_BITS = 128
    private const val ITERATIONS = 12000

    fun generateSaltBase64(): String {
        val bytes = ByteArray(SALT_LEN)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$saltBase64:$pin".toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(digest.digest(input), Base64.NO_WRAP)
    }

    fun encryptWithPassword(plainText: String, password: String): String {
        val random = SecureRandom()
        val salt = ByteArray(SALT_LEN).also { random.nextBytes(it) }
        val iv = ByteArray(IV_LEN).also { random.nextBytes(it) }

        val keySpec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val secretKey = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec)
        val aesKey = SecretKeySpec(secretKey.encoded, "AES")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, aesKey, GCMParameterSpec(TAG_LEN_BITS, iv))
        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        val combined = ByteArray(salt.size + iv.size + cipherText.size)
        System.arraycopy(salt, 0, combined, 0, salt.size)
        System.arraycopy(iv, 0, combined, salt.size, iv.size)
        System.arraycopy(cipherText, 0, combined, salt.size + iv.size, cipherText.size)

        return "GBY_ENC_V1:" + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decryptWithPassword(payload: String, password: String): String {
        require(payload.startsWith("GBY_ENC_V1:")) { "فرمت فایل رمزگذاری‌شده معتبر نیست." }
        val combined = Base64.decode(payload.removePrefix("GBY_ENC_V1:"), Base64.NO_WRAP)
        require(combined.size > SALT_LEN + IV_LEN) { "فایل پشتیبان آسیب دیده است." }

        val salt = combined.copyOfRange(0, SALT_LEN)
        val iv = combined.copyOfRange(SALT_LEN, SALT_LEN + IV_LEN)
        val cipherText = combined.copyOfRange(SALT_LEN + IV_LEN, combined.size)

        val keySpec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        val secretKey = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(keySpec)
        val aesKey = SecretKeySpec(secretKey.encoded, "AES")

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, aesKey, GCMParameterSpec(TAG_LEN_BITS, iv))
        val plainBytes = cipher.doFinal(cipherText)
        return String(plainBytes, Charsets.UTF_8)
    }

    fun maskSensitiveText(value: String): String {
        if (value.isBlank()) return "—"
        if (value.length <= 3) return "***"
        return value.take(2) + "****" + value.takeLast(2)
    }
}
