package com.example.data.repositories

import com.example.core.constants.StorageConstants
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.Account
import java.util.UUID

/**
 * Repository orchestrating user financial account data (bank balances, credit limits, cash)
 * matching the encrypted file storage pipeline.
 */
object AccountRepository {

    // Seed variables matching exactly the user prompt's dashboard defaults
    private val defaultAccounts = listOf(
        Account(
            id = "cash_account_id",
            name = "Cash hand",
            type = "cash",
            balance = 5000.00,
            createdAt = "2026-01-01T00:00:00Z"
        ),
        Account(
            id = "bank_account_id",
            name = "HDFC Savings",
            type = "bank",
            balance = 45000.00,
            createdAt = "2026-01-01T00:00:00Z"
        ),
        Account(
            id = "upi_account_id",
            name = "UPI / GPay",
            type = "upi",
            balance = 1200.00,
            createdAt = "2026-01-01T00:00:00Z"
        ),
        Account(
            id = "credit_account_id",
            name = "ICICI Credit Card",
            type = "credit",
            balance = -8000.00,
            creditLimit = 100000.00,
            billGenerationDate = 15,
            dueDate = 25,
            createdAt = "2026-01-01T00:00:00Z"
        )
    )

    /**
     * Reads account nodes from disk. If absent, seeds Indian-profile mockup accounts.
     */
    fun loadAccounts(): List<Account> {
        val key = SessionManager.getActiveKey()
        if (!FileService.fileExists(StorageConstants.FILE_ACCOUNTS)) {
            saveAccounts(defaultAccounts)
            return defaultAccounts
        }
        return try {
            val decryptedBytes = FileService.readEncrypted(StorageConstants.FILE_ACCOUNTS, key)
            val json = String(decryptedBytes, Charsets.UTF_8)
            MoshiHelper.fromJsonList<Account>(json) ?: defaultAccounts
        } catch (e: Exception) {
            defaultAccounts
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
     * Helper to obtain the default accounts structure.
     */
    fun getDefaultAccounts(): List<Account> = defaultAccounts
}
