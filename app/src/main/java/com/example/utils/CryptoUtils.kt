package com.example.utils

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoUtils {
    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BITS = 128
    private const val IV_LENGTH_BYTES = 12
    private const val KEY_SEED = "DivyanshiGirlsPG_AadhaarVault_2026_Secure"

    private fun deriveKey(): SecretKeySpec {
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest(KEY_SEED.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    fun encryptAadhaar(rawAadhaar: String): Pair<String, String> {
        val digits = rawAadhaar.filter(Char::isDigit)
        if (digits.isEmpty()) return "" to ""
        val last4 = digits.takeLast(4)
        return try {
            val iv = ByteArray(IV_LENGTH_BYTES)
            SecureRandom().nextBytes(iv)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.ENCRYPT_MODE, deriveKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            val encrypted = cipher.doFinal(digits.toByteArray(Charsets.UTF_8))
            val combined = iv + encrypted
            val encoded = Base64.encodeToString(combined, Base64.NO_WRAP)
            "AESGCM:$encoded" to last4
        } catch (_: Exception) {
            "" to last4
        }
    }

    fun decryptAadhaar(encryptedPayload: String): String {
        if (!encryptedPayload.startsWith("AESGCM:")) return ""
        return try {
            val combined = Base64.decode(encryptedPayload.removePrefix("AESGCM:"), Base64.NO_WRAP)
            if (combined.size <= IV_LENGTH_BYTES) return ""
            val iv = combined.copyOfRange(0, IV_LENGTH_BYTES)
            val cipherText = combined.copyOfRange(IV_LENGTH_BYTES, combined.size)
            val cipher = Cipher.getInstance(ALGORITHM)
            cipher.init(Cipher.DECRYPT_MODE, deriveKey(), GCMParameterSpec(TAG_LENGTH_BITS, iv))
            String(cipher.doFinal(cipherText), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    fun formatMaskedAadhaar(last4: String): String {
        return if (last4.isBlank()) "Not Provided" else "XXXX-XXXX-$last4"
    }
}
