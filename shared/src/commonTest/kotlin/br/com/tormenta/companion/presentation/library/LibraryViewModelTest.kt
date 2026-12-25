package br.com.tormenta.companion.presentation.library

import br.com.tormenta.companion.domain.model.Book
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryViewModelTest {
    private val books = listOf(
        Book(id = "a", title = "Tormenta Básico", category = "Básico", readerUrl = "https://example.com/a"),
        Book(id = "b", title = "Guia de Deuses", category = "Referência", readerUrl = "https://example.com/b"),
        Book(id = "c", title = "Livro sem leitor", category = "Básico")
    )

    @Test
    fun `viewmodel compartilha catalogo pesquisa e categorias`() {
        val viewModel = LibraryViewModel(books)
        val initial = viewModel.uiState.value
        assertEquals(listOf("a", "b"), initial.filteredBooks.map { it.id })
        assertEquals(listOf("Todos", "Básico", "Referência"), initial.categories)

        viewModel.changeQuery("deuses")
        assertEquals(listOf("b"), viewModel.uiState.value.filteredBooks.map { it.id })

        viewModel.changeQuery("")
        viewModel.selectCategory("Básico")
        assertEquals(listOf("a"), viewModel.uiState.value.filteredBooks.map { it.id })
    }

    @Test
    fun `limpar filtros restaura todo o catalogo legivel`() {
        val viewModel = LibraryViewModel(books)
        viewModel.selectCategory("Referência")
        viewModel.changeQuery("guia")
        viewModel.clearFilters()

        assertEquals(listOf("a", "b"), viewModel.uiState.value.filteredBooks.map { it.id })
    }
}
