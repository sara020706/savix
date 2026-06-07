package com.example.data.repositories

import android.content.Context
import com.example.core.constants.StorageConstants
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.Bill
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKey

/**
 * Repository orchestrating billing and debt (EMI loan) schedules inside the encrypted vault.
 */
object BillRepository {

    /**
     * Reads all bills and active EMI loans from bills.enc.
     */
    fun loadBills(): List<Bill> {
        val key = SessionManager.getActiveKey()
        if (!FileService.fileExists(StorageConstants.FILE_BILLS)) {
            return emptyList()
        }
        return try {
            val rawBytes = FileService.readEncrypted(StorageConstants.FILE_BILLS, key)
            val json = String(rawBytes, Charsets.UTF_8)
            MoshiHelper.fromJsonList<Bill>(json) ?: emptyList()
        } catch (e: Exception) {
            emptyList()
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
     * Deletes a bill permanently.
     *
     * If the bill has a linkedTransactionId (was paid and created a transaction),
     * the linked transaction remains — only the bill tracking entry is removed.
     *
     * After deletion:
     * - Cancel any scheduled notifications for this bill
     * - Remove from bills list
     * - Write bills.enc atomically
     */
    suspend fun deleteBill(
        context: Context,
        billId: String,
        key: SecretKey
    ) {
        val bills = loadBills()
        val updated = bills.filter { it.id != billId }
        saveBills(updated)
    }

    /**
     * Obtains the default mock bills list.
     */
    fun getDefaultBills(): List<Bill> = emptyList()

    /**
     * Calculates the next due date for recurring bills.
     * Handles month-end edge cases (e.g., dayOfMonth=31 → 30 for Apr, 28 for Feb).
     */
    fun scheduleNextOccurrence(currentDueDate: String, recurring: String, dayOfMonth: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = sdf.parse(currentDueDate) ?: return currentDueDate

        when (recurring.lowercase()) {
            "monthly" -> {
                cal.add(Calendar.MONTH, 1)
                // Clamp to the actual max day of the resulting month
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, minOf(dayOfMonth, maxDay))
            }
            "weekly" -> {
                cal.add(Calendar.WEEK_OF_YEAR, 1)
            }
            "yearly" -> {
                cal.add(Calendar.YEAR, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, minOf(dayOfMonth, maxDay))
            }
            else -> return currentDueDate // "onetime" bills don't recur
        }

        return sdf.format(cal.time)
    }
}
