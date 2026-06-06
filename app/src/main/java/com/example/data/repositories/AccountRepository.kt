package com.example.data.repositories

import android.content.Context
import com.example.core.constants.StorageConstants
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.Account
import com.example.domain.models.Transaction
import java.util.UUID
import javax.crypto.SecretKey

/**
 * Repository orchestrating user financial account data (bank balances, credit limits, cash)
 * matching the encrypted file storage pipeline.
 */
object AccountRepository {

    /**
     * Reads account nodes from disk.
     */
    fun loadAccounts(): List<Account> {
        val key = SessionManager.getActiveKey()
        if (!FileService.fileExists(StorageConstants.FILE_ACCOUNTS)) {
            return emptyList()
        }
        return try {
            val decryptedBytes = FileService.readEncrypted(StorageConstants.FILE_ACCOUNTS, key)
            val json = String(decryptedBytes, Charsets.UTF_8)
            MoshiHelper.fromJsonList<Account>(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Serializes and writes accounts list atomically back to accounts.enc.
     */
    fun saveAccounts(accounts: List<Account>) {
        val key = SessionManager.getActiveKey()
        val json = MoshiHelper.toJsonList(accounts)
        FileService.writeEncrypted(
            StorageConstants.FILE_ACCOUNTS,
            json.toByteArray(Charsets.UTF_8),
            key
        )
    }

    /**
     * Deletes an account.
     *
     * Safety checks before deletion:
     * - Cannot delete if the account has any transactions in any monthly chunk
     * - Cannot delete if any bill is linked to this account
     * If either check fails, throw VaultException(OPERATION_NOT_ALLOWED,
     * "Cannot delete account with existing transactions")
     *
     * If account has zero transactions and zero linked bills:
     * - Remove from accounts list
     * - Write accounts.enc atomically
     * - Recalculate summary net worth
     */
    suspend fun deleteAccount(
        context: Context,
        accountId: String,
        key: SecretKey
    ) {
        if (hasTransactionsOrBills(context, accountId, key)) {
            throw VaultException(
                VaultExceptionType.OPERATION_NOT_ALLOWED,
                "Cannot delete account with existing transactions or bills"
            )
        }

        val accounts = loadAccounts()
        val updated = accounts.filter { it.id != accountId }
        saveAccounts(updated)

        // Recalculate summary net worth
        SummaryRepository.generateAndSaveNewSummary()
    }

    /**
     * Check if the account has any transactions in any monthly chunk or any linked bills.
     */
    fun hasTransactionsOrBills(context: Context, accountId: String, key: SecretKey): Boolean {
        // 1. Check if any bill is linked to this account
        val bills = BillRepository.loadBills()
        if (bills.any { it.accountId == accountId }) {
            return true
        }

        // 2. Check if any transaction references this account in any monthly chunk
        try {
            val vaultDir = FileService.getVaultDirectory()
            val files = vaultDir.listFiles() ?: return false
            for (file in files) {
                if (file.name.startsWith("transactions_") && file.name.endsWith(".enc")) {
                    val decryptedBytes = FileService.readEncrypted(file.name, key)
                    val json = String(decryptedBytes, Charsets.UTF_8)
                    val txs = MoshiHelper.fromJsonList<Transaction>(json) ?: emptyList()
                    if (txs.any { it.accountId == accountId }) {
                        return true
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore
        }

        return false
    }

    /**
     * Helper to obtain the default accounts structure.
     */
    fun getDefaultAccounts(): List<Account> = emptyList()
}
