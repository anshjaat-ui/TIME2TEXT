package com.time2text.app.feature.templates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.time2text.app.domain.model.MessageTemplate
import com.time2text.app.domain.model.TemplateCategory
import com.time2text.app.domain.repository.MessageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class TemplatesUiState(
    val selectedCategory: TemplateCategory? = null,
    val searchQuery: String = "",
    val templates: List<MessageTemplate> = emptyList()
)

class TemplatesViewModel(
    private val repository: MessageRepository
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<TemplateCategory?>(null)
    private val searchQuery = MutableStateFlow("")

    val uiState: StateFlow<TemplatesUiState> = combine(
        repository.observeAllTemplates(),
        selectedCategory,
        searchQuery
    ) { all, cat, query ->
        val filtered = all
            .filter { cat == null || it.category == cat }
            .filter {
                query.isBlank() ||
                    it.title.contains(query, ignoreCase = true) ||
                    it.messageBody.contains(query, ignoreCase = true) ||
                    it.category.displayName.contains(query, ignoreCase = true)
            }
        TemplatesUiState(
            selectedCategory = cat,
            searchQuery = query,
            templates = filtered
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TemplatesUiState()
    )

    fun selectCategory(category: TemplateCategory?) {
        selectedCategory.value = category
    }

    fun updateSearch(query: String) {
        searchQuery.value = query
    }

    fun saveCustomTemplate(
        editingId: Long = 0L,
        title: String,
        category: TemplateCategory,
        body: String
    ) {
        if (title.isBlank() || body.isBlank()) return
        viewModelScope.launch {
            repository.saveTemplate(
                MessageTemplate(
                    id = editingId,
                    title = title.trim(),
                    category = category,
                    messageBody = body.trim(),
                    isBuiltIn = false,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun duplicateTemplate(template: MessageTemplate) {
        viewModelScope.launch {
            repository.saveTemplate(
                MessageTemplate(
                    id = 0L,
                    title = "${template.title} (Copy)",
                    category = template.category,
                    messageBody = template.messageBody,
                    isBuiltIn = false,
                    createdAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun deleteCustomTemplate(template: MessageTemplate) {
        if (template.isBuiltIn) return
        viewModelScope.launch {
            repository.deleteCustomTemplate(template.id)
        }
    }

    class Factory(private val repository: MessageRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TemplatesViewModel(repository) as T
        }
    }
}
