package com.example.data.repositories

import com.example.core.constants.StorageConstants
import com.example.core.utils.MoshiHelper
import com.example.data.crypto.SessionManager
import com.example.data.storage.FileService
import com.example.domain.models.Category
import java.util.UUID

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
        Category("category_savings_id", "Savings", "saving", null, "#06B6D4", "savings", true)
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
        return try {
            val rawBytes = FileService.readEncrypted(StorageConstants.FILE_CATEGORIES, key)
            val json = String(rawBytes, Charsets.UTF_8)
            MoshiHelper.fromJsonList<Category>(json) ?: defaultCategories
        } catch (e: Exception) {
            defaultCategories
        }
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
     * Resolves the default seeded categories list.
     */
    fun getDefaultCategories(): List<Category> = defaultCategories
}
