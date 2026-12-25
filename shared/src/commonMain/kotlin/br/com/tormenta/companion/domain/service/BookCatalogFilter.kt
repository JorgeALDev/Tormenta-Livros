package br.com.tormenta.companion.domain.service

import br.com.tormenta.companion.domain.model.Book

/**
 * Regras de pesquisa e filtragem do catálogo compartilhadas entre Desktop e Android.
 * A interface de cada plataforma continua responsável por apresentar os controles.
 */
object BookCatalogFilter {
    const val ALL_CATEGORIES = "Todos"

    /** Categorias presentes no conjunto de livros recebido, em ordem alfabética. */
    fun categories(books: List<Book>): List<String> =
        books.map { it.category.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()

    /**
     * Pesquisa título, autor, categoria e descrição, opcionalmente limitada a uma categoria.
     * A pesquisa ignora diferenças entre maiúsculas e minúsculas e espaços nas extremidades.
     */
    fun filter(
        books: List<Book>,
        query: String,
        selectedCategory: String = ALL_CATEGORIES
    ): List<Book> {
        val term = query.trim()

        return books.filter { book ->
            val matchesCategory = selectedCategory == ALL_CATEGORIES || book.category == selectedCategory
            val matchesQuery = term.isBlank() || listOf(
                book.title,
                book.authors,
                book.category,
                book.description
            ).any { field -> field.contains(term, ignoreCase = true) }

            matchesCategory && matchesQuery
        }
    }
}
