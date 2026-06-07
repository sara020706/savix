package com.example.presentation.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.errors.VaultException
import com.example.data.crypto.SessionManager
import com.example.data.repositories.CategoryRepository
import com.example.data.repositories.SummaryRepository
import com.example.domain.models.Category
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

sealed class CategoryState {
    object Loading : CategoryState()
    data class Success(val categories: List<Category>) : CategoryState()
    data class Error(val message: String) : CategoryState()
}

class CategoryViewModel : ViewModel() {

    private val _uiState = MutableStateFlow<CategoryState>(CategoryState.Loading)
    val uiState: StateFlow<CategoryState> = _uiState.asStateFlow()

    fun loadCategories() {
        viewModelScope.launch {
            _uiState.value = CategoryState.Loading
            try {
                val list = CategoryRepository.loadCategories()
                _uiState.value = CategoryState.Success(list)
            } catch (e: Exception) {
                _uiState.value = CategoryState.Error(e.message ?: "Failed to load categories")
            }
        }
    }

    fun addCategory(
        name: String,
        type: String,
        budgetCap: Double?,
        colorHex: String,
        icon: String
    ) {
        viewModelScope.launch {
            _uiState.value = CategoryState.Loading
            try {
                val current = CategoryRepository.loadCategories().toMutableList()
                val newCat = Category(
                    id = "category_custom_${UUID.randomUUID()}",
                    name = name,
                    type = type,
                    budgetCap = budgetCap,
                    colorHex = colorHex,
                    icon = icon,
                    isDefault = false
                )
                current.add(newCat)
                CategoryRepository.saveCategories(current)
                SummaryRepository.generateAndSaveNewSummary()
                loadCategories()
            } catch (e: Exception) {
                _uiState.value = CategoryState.Error(e.message ?: "Failed to add category")
            }
        }
    }

    fun updateCategoryLimit(categoryId: String, budgetCap: Double?) {
        viewModelScope.launch {
            _uiState.value = CategoryState.Loading
            try {
                val updatedList = CategoryRepository.loadCategories().map {
                    if (it.id == categoryId) it.copy(budgetCap = budgetCap) else it
                }
                CategoryRepository.saveCategories(updatedList)
                SummaryRepository.generateAndSaveNewSummary()
                loadCategories()
            } catch (e: Exception) {
                _uiState.value = CategoryState.Error(e.message ?: "Failed to update category limit")
            }
        }
    }

    fun deleteCategory(context: Context, categoryId: String) {
        viewModelScope.launch {
            _uiState.value = CategoryState.Loading
            try {
                val key = SessionManager.getActiveKey()
                CategoryRepository.deleteCategory(context, categoryId, key)
                SummaryRepository.generateAndSaveNewSummary()
                loadCategories()
            } catch (e: VaultException) {
                _uiState.value = CategoryState.Error(e.message ?: "Delete failed")
            } catch (e: Exception) {
                _uiState.value = CategoryState.Error(e.message ?: "Delete failed")
            }
        }
    }
}
