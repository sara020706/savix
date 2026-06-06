package com.example.data.repositories

import com.example.core.constants.StorageConstants
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.Category
import java.util.UUID

import android.content.Context
import com.example.core.errors.VaultException
import com.example.core.errors.VaultExceptionType
import com.example.domain.models.Transaction
import javax.crypto.SecretKey

/**
 * Repository coordinating transaction categories in the secure space.
 * Responsible for seeding default categories when first initialized.
 */
object CategoryRepository {

    private val defaultCategories = listOf(
        Category("category_food_id", "Food", "need", 8000.0, "#10B981", "restaurant", true),
        Category("category_transport_id", "Transport", "need", 3000.0, "#3B82F6", "directions_car", true),
        Category("category_bills_id", "Rent/Bills", "need", 25000.0, "#EF4444", "home", true),
        Category("category_entertainment_id", "Entertainment", "want", 5000.0, "#F59E0B", "movie", true),
        Category("category_shopping_id", "Shopping", "want", 10000.0, "#EC4899", "shopping_bag", true),
        Category("category_savings_id", "Savings", "saving", null, "#06B6D4", "savings", true),
        Category("category_other_id", "Other", "need", 5000.0, "#9E9E9E", "more_horiz", true)
    )

    /**
     * Reads all category profiles from disk. If absent, triggers default seeding.
     */
    fun loadCategories(): List<Category> {
        val key = SessionManager.getActiveKey()
        if (!FileService.fileExists(StorageConstants.FILE_CATEGORIES)) {
            saveCategories(defaultCategories)
            return defaultCategories
        }
        val list = try {
            val rawBytes = FileService.readEncrypted(StorageConstants.FILE_CATEGORIES, key)
            val json = String(rawBytes, Charsets.UTF_8)
            MoshiHelper.fromJsonList<Category>(json) ?: defaultCategories
        } catch (e: Exception) {
            defaultCategories
        }

        // Dynamically add "Other" category to existing installations
        if (list.none { it.id == "category_other_id" }) {
            val otherCategory = Category("category_other_id", "Other", "need", 5000.0, "#9E9E9E", "more_horiz", true)
            val updated = list + otherCategory
            saveCategories(updated)
            return updated
        }
        return list
    }

    /**
     * Formats and commits the updated category profiles back to the encrypted file.
     */
    fun saveCategories(categories: List<Category>) {
        val key = SessionManager.getActiveKey()
        val json = MoshiHelper.toJsonList(categories)
        FileService.writeEncrypted(StorageConstants.FILE_CATEGORIES, json.toByteArray(Charsets.UTF_8), key)
    }

    /**
     * Deletes a custom category.
     *
     * Safety checks:
     * - Cannot delete default categories (isDefault == true)
     * - Cannot delete if any transaction references this categoryId
     *
     * If safe to delete:
     * - Remove from categories list
     * - Write categories.enc atomically
     */
    suspend fun deleteCategory(
        context: Context,
        categoryId: String,
        key: SecretKey
    ) {
        val categories = loadCategories()
        val target = categories.find { it.id == categoryId } ?: throw VaultException(
            VaultExceptionType.FILE_NOT_FOUND,
            "Category not found"
        )

        if (target.isDefault) {
            throw VaultException(
                VaultExceptionType.OPERATION_NOT_ALLOWED,
                "Cannot delete default categories"
            )
        }

        if (hasTransactionsForCategory(categoryId, key)) {
            throw VaultException(
                VaultExceptionType.OPERATION_NOT_ALLOWED,
                "Cannot delete category referenced by transactions"
            )
        }

        val updated = categories.filter { it.id != categoryId }
        saveCategories(updated)
    }

    private fun hasTransactionsForCategory(categoryId: String, key: SecretKey): Boolean {
        try {
            val vaultDir = FileService.getVaultDirectory()
            val files = vaultDir.listFiles() ?: return false
            for (file in files) {
                if (file.name.startsWith("transactions_") && file.name.endsWith(".enc")) {
                    val decryptedBytes = FileService.readEncrypted(file.name, key)
                    val json = String(decryptedBytes, Charsets.UTF_8)
                    val txs = MoshiHelper.fromJsonList<Transaction>(json) ?: emptyList()
                    if (txs.any { it.categoryId == categoryId }) {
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
     * Resolves the default seeded categories list.
     */
    fun getDefaultCategories(): List<Category> = defaultCategories
}
