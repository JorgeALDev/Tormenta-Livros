package br.com.tormenta.companion.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReaderIntegrationTest {
    @Test
    fun `progresso calcula a posicao relativa da pagina`() {
        val snapshot = ReaderRuntimeSnapshot(
            tabId = "sessao-1",
            bookId = "livro-base",
            currentPage = 51,
            totalPages = 101
        )
        assertEquals(0.5f, snapshot.progressFraction)
    }

    @Test
    fun `progresso permanece seguro quando total de paginas e desconhecido`() {
        val snapshot = ReaderRuntimeSnapshot(
            tabId = "sessao-1",
            bookId = "livro-base",
            currentPage = 12
        )
        assertEquals(0f, snapshot.progressFraction)
    }

    @Test
    fun `a unica capacidade da ponte e restaurar pagina`() {
        assertEquals(listOf("goToPage"), ReaderCommand.entries.map { it.wireName })
    }

    @Test
    fun `capacidade de restaurar pagina e consultada pelo contrato compartilhado`() {
        val snapshot = ReaderRuntimeSnapshot(
            tabId = "sessao-1",
            bookId = "livro-base",
            availableCommands = setOf(ReaderCommand.GO_TO_PAGE.wireName)
        )
        assertTrue(snapshot.supports(ReaderCommand.GO_TO_PAGE))
    }

    @Test
    fun `sessao compartilhada preserva ultima pagina e painel secundario`() {
        val session = SavedSession(
            tabs = listOf(
                SavedBrowserTab(
                    id = "aba-1",
                    bookId = "livro-base",
                    lastUrl = "https://online.anyflip.com/jbukt/ljji/",
                    lastPage = 42,
                    lastPageLabel = "42-43/407"
                ),
                SavedBrowserTab(id = "aba-2", bookId = "ameacas-de-arton")
            ),
            activeTabId = "aba-1",
            secondaryTabId = "aba-2",
            splitView = true
        )
        assertEquals(42, session.tabs.first().lastPage)
        assertEquals("42-43/407", session.tabs.first().lastPageLabel)
        assertEquals("aba-2", session.secondaryTabId)
        assertTrue(session.splitView)
    }

    @Test
    fun `catalogo compartilhado contem dez publicacoes`() {
        assertEquals(10, br.com.tormenta.companion.data.local.CatalogoInicial.livros.size)
    }
}
