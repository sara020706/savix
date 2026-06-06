package com.example.data.repositories

import com.example.core.constants.StorageConstants
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.Bill
import java.util.UUID

/**
 * Repository orchestrating billing and debt (EMI loan) schedules inside the encrypted vault.
 */
object BillRepository {

    private val defaultBills = listOf(
        Bill(
            id = "bill_jio_recharge_id",
            name = "Jio Recharge",
            type = "recharge",
            amount = 299.00,
            dueDate = "2026-06-15",
            dayOfMonth = 15,
            recurring = "monthly",
            status = "unpaid",
            accountId = "upi_account_id",
            categoryId = "need",
            notifyDaysBefore = 3,
            createdAt = "2026-05-01T00:00:00Z"
        ),
        Bill(
            id = "bill_netflix_id",
            name = "Netflix Premium",
            type = "subscription",
            amount = 649.00,
            dueDate = "2026-06-18",
            dayOfMonth = 18,
            recurring = "monthly",
            status = "unpaid",
            accountId = "credit_account_id",
            categoryId = "want",
            notifyDaysBefore = 2,
            createdAt = "2026-05-01T00:00:00Z"
        ),
        Bill(
            id = "loan_hdfc_id",
            name = "HDFC Car Loan EMI",
            type = "loan",
            amount = 10138.00,
            dueDate = "2026-06-10",
            dayOfMonth = 10,
            recurring = "monthly",
            status = "unpaid",
            accountId = "bank_account_id",
            categoryId = "need",
            notifyDaysBefore = 5,
            createdAt = "2026-01-01T00:00:00Z",
            principal = 500000.00,
            interestRate = 8.5,
            tenureMonths = 60,
            emiAmount = 10138.00,
            remainingEmis = 48,
            lender = "HDFC Bank"
        )
    )

    /**
     * Reads all bills and active EMI loans from bills.enc. Seeds mock billing states if first load.
     */
    fun loadBills(): List<Bill> {
        val key = SessionManager.getActiveKey()
        if (!FileService.fileExists(StorageConstants.FILE_BILLS)) {
            saveBills(defaultBills)
            return defaultBills
        }
        return try {
            val rawBytes = FileService.readEncrypted(StorageConstants.FILE_BILLS, key)
            val json = String(rawBytes, Charsets.UTF_8)
            MoshiHelper.fromJsonList<Bill>(json) ?: defaultBills
        } catch (e: Exception) {
            defaultBills
        }
    }

    /**
     * Encrypts and writes bills back to disk atomically.
     */
    fun saveBills(bills: List<Bill>) {
        val key = SessionManager.getActiveKey()
        val json = MoshiHelper.toJsonList(bills)
        FileService.writeEncrypted(
            StorageConstants.FILE_BILLS,
            json.toByteArray(Charsets.UTF_8),
            key
        )
    }

    /**
     * Obtains the default mock bills list.
     */
    fun getDefaultBills(): List<Bill> = defaultBills
}
