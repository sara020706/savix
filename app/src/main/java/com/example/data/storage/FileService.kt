package com.example.data.storage

import android.content.Context
import com.example.core.constants.StorageConstants
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import com.example.core.utils.AtomicFileWriter
import com.example.data.crypto.CryptoService
import java.io.File
import javax.crypto.SecretKey

/**
 * Singleton service managing storage mechanics of on-device encrypted files.
 * Handles checks, deletions, and standard encrypted file read/write bridges in our private domain.
 */
object FileService {

    private var baseVaultDir: File? = null

    /**
     * Initializes the FileService base directory relative to the host secure application files folder.
     */
    fun initialize(context: Context) {
        val baseDir = context.applicationContext.filesDir
        baseVaultDir = File(baseDir, StorageConstants.VAULT_DIR).apply {
            if (!exists()) {
                mkdirs()
            }
        }
    }

    private fun getVaultDirectory(): File {
        return baseVaultDir ?: throw VaultException(
            VaultExceptionType.UNKNOWN,
            "FileService was evaluated without prior context initialization."
        )
    }

    /**
     * Resolves the java.io.File object representing the secure file on disk.
     */
    fun getFile(filename: String): File {
        return File(getVaultDirectory(), filename)
    }

    /**
     * Resolves absolute absolute file path pointer for exports/debugging.
     */
    fun getFilePath(filename: String): String {
        return getFile(filename).absolutePath
    }

    /**
     * Checks if a specific storage file node exists.
     */
    fun fileExists(filename: String): Boolean {
        return getFile(filename).exists()
    }

    /**
     * Deletes a given secure file from disk.
     */
    fun deleteFile(filename: String): Boolean {
        val file = getFile(filename)
        return if (file.exists()) {
            file.delete()
        } else {
            false
        }
    }

    /**
     * Wipes all transaction and dashboard encryptions inside our local workspace on logout/reset.
     */
    fun clearAllVaultData() {
        try {
            val dir = getVaultDirectory()
            dir.listFiles()?.forEach { file ->
                file.delete()
            }
        } catch (_: Exception) {}
    }

    /**
     * Performs standard authenticated AES GCM encryption and writes output atomically to disk.
     */
    @Throws(VaultException::class)
    fun writeEncrypted(filename: String, plaintextBytes: ByteArray, key: SecretKey) {
        val target = getFile(filename)
        val encryptedData = CryptoService.encrypt(plaintextBytes, key)
        AtomicFileWriter.writeBytes(target, encryptedData)
    }

    /**
     * Reads base raw bytes from disk and decrypts using authenticated AES GCM block structures.
     */
    @Throws(VaultException::class)
    fun readEncrypted(filename: String, key: SecretKey): ByteArray {
        val source = getFile(filename)
        if (!source.exists()) {
            throw VaultException(
                VaultExceptionType.FILE_NOT_FOUND,
                "Requested local security data does not exist on disk: $filename"
            )
        }
        return try {
            val encryptedBytes = source.readBytes()
            CryptoService.decrypt(encryptedBytes, key)
        } catch (e: Exception) {
            if (e is VaultException) throw e
            throw VaultException(
                VaultExceptionType.DECRYPTION_FAILED,
                "Unable to securely decipher on-disk bytes for node: $filename",
                e
            )
        }
    }
}
