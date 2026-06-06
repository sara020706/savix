package com.example.core.utils

import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import java.io.File
import java.io.FileOutputStream

/**
 * Utility executing atomic writes on-disk by persisting payload to a temporary file
 * and subsequently doing a safe system rename. This prevents corruptions of the financial vault.
 */
object AtomicFileWriter {

    /**
     * Atomically writes byte payload to the target destination.
     * Writes first to [targetFile].tmp, flushes, syncs to disk channels, deletes the previous target, and renames.
     */
    @Throws(VaultException::class)
    fun writeBytes(targetFile: File, bytes: ByteArray) {
        val parentDir = targetFile.parentFile
        if (parentDir != null && !parentDir.exists()) {
            if (!parentDir.mkdirs()) {
                throw VaultException(
                    VaultExceptionType.FILE_WRITE_FAILED,
                    "Failed to create parent directory for vault: ${parentDir.absolutePath}"
                )
            }
        }

        val tempFile = File(parentDir, "${targetFile.name}.tmp")
        try {
            FileOutputStream(tempFile).use { fos ->
                fos.write(bytes)
                fos.flush()
                fos.channel.force(true) // Ensure it physically reaches disk
            }

            if (targetFile.exists()) {
                if (!targetFile.delete()) {
                    throw VaultException(
                        VaultExceptionType.FILE_WRITE_FAILED,
                        "Failed to delete existing target file during atomic update: ${targetFile.absolutePath}"
                    )
                }
            }

            if (!tempFile.renameTo(targetFile)) {
                throw VaultException(
                    VaultExceptionType.FILE_WRITE_FAILED,
                    "Failed to complete transactional rename to final destination: ${targetFile.absolutePath}"
                )
            }
        } catch (e: Exception) {
            if (tempFile.exists()) {
                tempFile.delete()
            }
            if (e is VaultException) throw e
            throw VaultException(
                VaultExceptionType.FILE_WRITE_FAILED,
                "Atomic disk write crashed for file: ${targetFile.absolutePath}",
                e
            )
        }
    }
}
