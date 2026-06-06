package com.example.core.constants

object StorageConstants {
    const val VAULT_DIR = "vault_data"
    const val FILE_ACCOUNTS = "accounts.enc"
    const val FILE_CATEGORIES = "categories.enc"
    const val FILE_BILLS = "bills.enc"
    const val FILE_SUMMARY = "summary.enc"

    /**
     * Gets the file name for a specific monthly transaction chunk, e.g. "transactions_2026_06.enc"
     */
    fun getMonthlyTransactionsFileName(year: Int, month: Int): String {
        val monthStr = if (month < 10) "0$month" else "$month"
        return "transactions_${year}_$monthStr.enc"
    }
}
