package com.example.presentation.viewmodel

import android.content.Context
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.constants.StorageConstants
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import com.example.data.crypto.CryptoService
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.security.SecureRandom

sealed class SettingsState {
    object Idle : SettingsState()
    object Loading : SettingsState()
    data class Success(val message: String) : SettingsState()
    data class Error(val message: String) : SettingsState()
}

/**
 * ViewModel governing security migrations, backup simulations, and settings configurations.
 */
class SettingsViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<SettingsState>(SettingsState.Idle)
    val uiState: StateFlow<SettingsState> = _uiState.asStateFlow()

    /**
     * Re-keys the entire local database in memory:
     * Loads, deciphers, re-encapsulates under the derived key, and safely overwrites all accounts, categories,
     * bills, summaries, and monthly transaction logs without losing historical notes or reference numbers.
     */
    fun changeMasterPassword(context: Context, oldPass: String, newPass: String) {
        _uiState.value = SettingsState.Loading
        viewModelScope.launch {
            try {
                val activeKey = SessionManager.getActiveKey()

                // 1. Verify old credentials match active key states
                val verifiedKey = CryptoService.verifyAndUnlock(context, oldPass)
                    ?: throw VaultException(
                        VaultExceptionType.WRONG_PASSWORD,
                        "Password verification failed: Entered current password is incorrect."
                    )
                if (!verifiedKey.encoded.contentEquals(activeKey.encoded)) {
                    throw VaultException(
                        VaultExceptionType.WRONG_PASSWORD,
                        "Password verification failed: Entered current password is incorrect."
                    )
                }

                if (newPass.length < 8) {
                    throw VaultException(
                        VaultExceptionType.KEY_DERIVATION_FAILED,
                        "New password must contain at least 8 characters."
                    )
                }

                // 2. Read raw decrypted buffers onto volatile RAM before destroying keys
                val accountsBytes = if (FileService.fileExists(StorageConstants.FILE_ACCOUNTS)) {
                    FileService.readEncrypted(StorageConstants.FILE_ACCOUNTS, activeKey)
                } else null

                val categoriesBytes = if (FileService.fileExists(StorageConstants.FILE_CATEGORIES)) {
                    FileService.readEncrypted(StorageConstants.FILE_CATEGORIES, activeKey)
                } else null

                val billsBytes = if (FileService.fileExists(StorageConstants.FILE_BILLS)) {
                    FileService.readEncrypted(StorageConstants.FILE_BILLS, activeKey)
                } else null

                val summaryBytes = if (FileService.fileExists(StorageConstants.FILE_SUMMARY)) {
                    FileService.readEncrypted(StorageConstants.FILE_SUMMARY, activeKey)
                } else null

                // Enumerate and read monthly chunks
                val monthlyChuncks = mutableMapOf<String, ByteArray>()
                // Traverse storage folder
                for (year in 2024..2027) {
                    for (month in 1..12) {
                        val chunkName = StorageConstants.getMonthlyTransactionsFileName(year, month)
                        if (FileService.fileExists(chunkName)) {
                            monthlyChuncks[chunkName] = FileService.readEncrypted(chunkName, activeKey)
                        }
                    }
                }

                // 3. Setup new cryptographic signature files
                val newSalt = ByteArray(16)
                SecureRandom().nextBytes(newSalt)
                val newKey = CryptoService.deriveKey(newPass, newSalt)

                // 4. Overwrite physical files with newly derived AES tokens
                if (accountsBytes != null) {
                    FileService.writeEncrypted(StorageConstants.FILE_ACCOUNTS, accountsBytes, newKey)
                }
                if (categoriesBytes != null) {
                    FileService.writeEncrypted(StorageConstants.FILE_CATEGORIES, categoriesBytes, newKey)
                }
                if (billsBytes != null) {
                    FileService.writeEncrypted(StorageConstants.FILE_BILLS, billsBytes, newKey)
                }
                if (summaryBytes != null) {
                    FileService.writeEncrypted(StorageConstants.FILE_SUMMARY, summaryBytes, newKey)
                }

                monthlyChuncks.forEach { (name, bytes) ->
                    FileService.writeEncrypted(name, bytes, newKey)
                }

                // 5. Establish secure check string
                val checkBytes = "VAULT_OK_V1".toByteArray(Charsets.UTF_8)
                val verificationBlob = CryptoService.encrypt(checkBytes, newKey)

                // Write credentials structure to EncryptedPrefsHelper (same as CryptoService)
                com.example.core.security.EncryptedPrefsHelper.write(context, "savix_vault_salt_b64", Base64.encodeToString(newSalt, Base64.NO_WRAP))
                com.example.core.security.EncryptedPrefsHelper.write(context, "savix_verification_blob_b64", Base64.encodeToString(verificationBlob, Base64.NO_WRAP))

                // 6. Transition live key SessionManager reference
                SessionManager.unlock(newKey)

                // 7. Update biometric stored password if biometrics are enabled
                val userPrefs = context.getSharedPreferences("savix_user_prefs", Context.MODE_PRIVATE)
                if (userPrefs.getBoolean("biometric_enabled", false)) {
                    com.example.data.crypto.BiometricKeyManager.updateStoredPassword(context, newPass)
                }

                _uiState.value = SettingsState.Success("Vault re-keyed successfully under new master credentials.")
            } catch (e: Exception) {
                _uiState.value = SettingsState.Error(e.message ?: "Failed block re-encryption routine.")
            }
        }
    }

    fun exportBackup(context: Context, outputStream: OutputStream) {
        _uiState.value = SettingsState.Loading
        viewModelScope.launch {
            try {
                val saltB64 = com.example.core.security.EncryptedPrefsHelper.read(context, "savix_vault_salt_b64") ?: ""
                val verificationB64 = com.example.core.security.EncryptedPrefsHelper.read(context, "savix_verification_blob_b64") ?: ""
                
                val metadataJson = """
                    {
                        "savix_vault_salt_b64": "$saltB64",
                        "savix_verification_blob_b64": "$verificationB64"
                    }
                """.trimIndent()

                java.util.zip.ZipOutputStream(outputStream).use { zos ->
                    // 1. Write metadata
                    val metadataEntry = java.util.zip.ZipEntry("backup_metadata.json")
                    zos.putNextEntry(metadataEntry)
                    zos.write(metadataJson.toByteArray(Charsets.UTF_8))
                    zos.closeEntry()

                    // 2. Write vault files
                    val vaultDir = FileService.getVaultDirectory()
                    val files = vaultDir.listFiles() ?: emptyArray()
                    for (file in files) {
                        if (file.isFile && file.name.endsWith(".enc")) {
                            val entry = java.util.zip.ZipEntry(file.name)
                            zos.putNextEntry(entry)
                            zos.write(file.readBytes())
                            zos.closeEntry()
                        }
                    }
                }
                _uiState.value = SettingsState.Success("Backup exported successfully.")
            } catch (e: Exception) {
                _uiState.value = SettingsState.Error("Backup export failed: ${e.message}")
            }
        }
    }

    fun importBackup(context: Context, inputStream: InputStream, passwordStr: String) {
        _uiState.value = SettingsState.Loading
        viewModelScope.launch {
            try {
                val tempDir = File(context.cacheDir, "savix_import_temp").apply {
                    if (exists()) deleteRecursively()
                    mkdirs()
                }

                var saltB64 = ""
                var verificationB64 = ""
                val extractedFiles = mutableListOf<File>()

                java.util.zip.ZipInputStream(inputStream).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (entry.name == "backup_metadata.json") {
                            val content = zis.readBytes().toString(Charsets.UTF_8)
                            val saltRegex = "\"savix_vault_salt_b64\"\\s*:\\s*\"([^\"]+)\"".toRegex()
                            val verRegex = "\"savix_verification_blob_b64\"\\s*:\\s*\"([^\"]+)\"".toRegex()
                            saltB64 = saltRegex.find(content)?.groupValues?.get(1) ?: ""
                            verificationB64 = verRegex.find(content)?.groupValues?.get(1) ?: ""
                        } else if (entry.name.endsWith(".enc")) {
                            val tempFile = File(tempDir, entry.name)
                            tempFile.writeBytes(zis.readBytes())
                            extractedFiles.add(tempFile)
                        }
                        entry = zis.nextEntry
                    }
                }

                if (saltB64.isEmpty() || verificationB64.isEmpty()) {
                    throw VaultException(VaultExceptionType.UNKNOWN, "Invalid backup archive: missing metadata.")
                }

                val saltBytes = Base64.decode(saltB64, Base64.NO_WRAP)
                val verificationBlob = Base64.decode(verificationB64, Base64.NO_WRAP)

                val derivedKey = CryptoService.deriveKey(passwordStr, saltBytes)
                val decrypted = try {
                    CryptoService.decrypt(verificationBlob, derivedKey)
                } catch (e: Exception) {
                    null
                }

                if (decrypted == null || String(decrypted, Charsets.UTF_8) != "VAULT_OK_V1") {
                    throw VaultException(VaultExceptionType.WRONG_PASSWORD, "Incorrect backup password.")
                }

                SessionManager.lock()
                FileService.clearAllVaultData()

                val vaultDir = FileService.getVaultDirectory()
                for (tempFile in extractedFiles) {
                    val destFile = File(vaultDir, tempFile.name)
                    tempFile.copyTo(destFile, overwrite = true)
                }

                com.example.core.security.EncryptedPrefsHelper.write(context, "savix_vault_salt_b64", saltB64)
                com.example.core.security.EncryptedPrefsHelper.write(context, "savix_verification_blob_b64", verificationB64)

                SessionManager.unlock(derivedKey)
                SummaryRepository.generateAndSaveNewSummary()
                tempDir.deleteRecursively()
                _uiState.value = SettingsState.Success("Backup imported successfully. Session unlocked.")
            } catch (e: Exception) {
                _uiState.value = SettingsState.Error(e.message ?: "Failed backup import.")
            }
        }
    }

    fun clearState() {
        _uiState.value = SettingsState.Idle
    }
}
