package com.powerlock.security.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts and stores intruder capture JPEGs locally inside app-private storage
 * using AES-256-GCM backed by AndroidKeyStore.
 *
 * - Never writes unencrypted photos to disk or public MediaStore/Gallery.
 * - Never uploads photos to any server.
 * - Decryption happens strictly in memory for rendering inside Security Logs.
 */
class EncryptedPhotoStorage(context: Context) {

    private val appContext = context.applicationContext
    private val storageDir: File = File(appContext.filesDir, DIR_NAME).apply { mkdirs() }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun saveEncrypted(fileName: String, plainJpegBytes: ByteArray): Boolean {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainJpegBytes)

            val outFile = File(storageDir, sanitizeFileName(fileName))
            outFile.outputStream().use { out ->
                out.write(iv.size)
                out.write(iv)
                out.write(cipherBytes)
            }
            true
        }.getOrDefault(false)
    }

    fun decryptToBytes(fileName: String): ByteArray? {
        return runCatching {
            val inFile = File(storageDir, sanitizeFileName(fileName))
            if (!inFile.exists()) return null
            val allBytes = inFile.readBytes()
            if (allBytes.size < 2) return null
            val ivLength = allBytes[0].toInt() and 0xFF
            if (allBytes.size <= 1 + ivLength) return null
            val iv = allBytes.copyOfRange(1, 1 + ivLength)
            val cipherBytes = allBytes.copyOfRange(1 + ivLength, allBytes.size)

            val cipher = Cipher.getInstance(TRANSFORMATION)
            val spec = GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), spec)
            cipher.doFinal(cipherBytes)
        }.getOrNull()
    }

    fun deleteFile(fileName: String): Boolean {
        val target = File(storageDir, sanitizeFileName(fileName))
        return if (target.exists()) target.delete() else true
    }

    fun deleteAllFiles(): Int {
        val files = storageDir.listFiles() ?: return 0
        var deleted = 0
        files.forEach { file ->
            if (file.isFile && file.delete()) deleted++
        }
        return deleted
    }

    private fun sanitizeFileName(fileName: String): String {
        return fileName.substringAfterLast('/').substringAfterLast('\\')
    }

    companion object {
        private const val DIR_NAME = "intruder_photos"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "powerlock_intruder_photo_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_LENGTH_BITS = 128
    }
}
