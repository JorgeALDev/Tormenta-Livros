package br.com.tormenta.companion.domain.service

import br.com.tormenta.companion.domain.model.Book
import kotlin.test.Test
import kotlin.test.assertEquals

class BookCatalogFilterTest {
    private val books = listOf(
        Book(
            id = "livro-base",
            title = "Tormenta20 — Livro Básico",
            category = "Regras e referências",
            description = "Regras para jogadores e mestres.",
            authors = "Guilherme Dei Svaldi e J. M. Trevisan"
        ),
        Book(
            id = "ameacas",
            title = "Ameaças de Arton",
            category = "Criaturas e ameaças",
            description = "Criaturas e desafios do cenário.",
            authors = "Guilherme Dei Svaldi"
        ),
        Book(
            id = "coracao",
            title = "Coração de Rubi",
            category = "Aventuras",
            description = "Uma campanha de aventura.",
            authors = "Lucas Zorzo"
        )
    )

    @Test
    fun `pesquisa encontra titulo sem diferenciar maiusculas`() {
        assertEquals(listOf("ameacas"), BookCatalogFilter.filter(books, "AMEAÇAS").map { it.id })
    }

    @Test
    fun `pesquisa encontra autor`() {
        assertEquals(
            listOf("livro-base", "ameacas"),
            BookCatalogFilter.filter(books, "Guilherme Dei Svaldi").map { it.id }
        )
    }

    @Test
    fun `pesquisa encontra descricao`() {
        assertEquals(listOf("livro-base"), BookCatalogFilter.filter(books, "jogadores e mestres").map { it.id })
    }

    @Test
    fun `pesquisa encontra categoria`() {
        assertEquals(listOf("coracao"), BookCatalogFilter.filter(books, "Aventuras").map { it.id })
    }

    @Test
    fun `categoria limita resultados mesmo com pesquisa`() {
        assertEquals(
            listOf("ameacas"),
            BookCatalogFilter.filter(books, "Guilherme", "Criaturas e ameaças").map { it.id }
        )
    }

    @Test
    fun `categoria todos mantem todos os resultados quando pesquisa esta vazia`() {
        assertEquals(books, BookCatalogFilter.filter(books, "  ", BookCatalogFilter.ALL_CATEGORIES))
    }

    @Test
    fun `categorias sao distintas e ordenadas`() {
        val duplicated = books + books.first().copy(id = "livro-base-2")
        assertEquals(
            listOf("Aventuras", "Criaturas e ameaças", "Regras e referências"),
            BookCatalogFilter.categories(duplicated)
        )
    }
}
