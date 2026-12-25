package br.com.tormenta.companion.presentation.library

import androidx.lifecycle.ViewModel
import br.com.tormenta.companion.domain.model.Book
import br.com.tormenta.companion.domain.service.BookCatalogFilter
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** Estado completo de apresentação da Biblioteca, compartilhado entre Android e Desktop. */
data class LibraryUiState(
    val books: List<Book> = emptyList(),
    val query: String = "",
    val selectedCategory: String = BookCatalogFilter.ALL_CATEGORIES
) {
    /** Categorias e resultados derivados da mesma fonte de dados. */
    val categories: List<String>
        get() = listOf(BookCatalogFilter.ALL_CATEGORIES) + BookCatalogFilter.categories(books)

    val filteredBooks: List<Book>
        get() = BookCatalogFilter.filter(books, query, selectedCategory)
}

/**
 * ViewModel compartilhado da Biblioteca.
 * Recebe o catálogo pelo construtor e não conhece Context, Activity ou navegador nativo.
 */
class LibraryViewModel(books: List<Book>) : ViewModel() {
    private val _uiState = MutableStateFlow(
        LibraryUiState(books = books.filter { it.hasReaderUrl })
    )
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    fun changeQuery(query: String) {
        _uiState.update { it.copy(query = query) }
    }

    fun selectCategory(category: String) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun clearFilters() {
        _uiState.update { it.copy(query = "", selectedCategory = BookCatalogFilter.ALL_CATEGORIES) }
    }
}
