package dev.chainline

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

object Backup {
    private val format = "Chainline/1".toByteArray()
    const val LIMIT = 2_000_000

    private fun derive(password: CharArray, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password, salt, 600000, 256)
        try {
            val encoded = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            return SecretKeySpec(encoded, "AES").also { encoded.fill(0) }
        } finally {
            spec.clearPassword()
        }
    }

    fun seal(key: SecretKey, data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        check(cipher.iv.size == 12)
        cipher.updateAAD(format)
        return cipher.iv + cipher.doFinal(data)
    }

    fun open(key: SecretKey, data: ByteArray): ByteArray {
        require(data.size >= 28)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, data, 0, 12))
        cipher.updateAAD(format)
        return cipher.doFinal(data, 12, data.size - 12)
    }

    fun export(password: CharArray, data: ByteArray): ByteArray {
        require(password.size >= 12 && data.size <= LIMIT - 64)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return format + salt + seal(derive(password, salt), data)
    }

    fun restore(password: CharArray, file: ByteArray): ByteArray {
        require(file.size in (format.size + 44)..LIMIT && file.copyOf(format.size).contentEquals(format))
        val start = format.size + 16
        return open(derive(password, file.copyOfRange(format.size, start)), file.copyOfRange(start, file.size))
    }
}
