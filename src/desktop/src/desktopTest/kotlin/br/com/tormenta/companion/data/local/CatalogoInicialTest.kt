package br.com.tormenta.companion.data.local

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CatalogoInicialTest {
    @Test
    fun `livro basico aparece uma unica vez e usa jogo do ano`() {
        val livrosBasicos = CatalogoInicial.livros.filter { it.id == "livro-base" }
        assertEquals(1, livrosBasicos.size)
        val livro = livrosBasicos.single()
        assertTrue(livro.title.contains("Jogo do Ano"))
        assertEquals("https://online.anyflip.com/jbukt/ljji/", livro.readerUrl)
    }

    @Test
    fun `todos os livros do acervo possuem leitor desktop do AnyFlip`() {
        assertEquals(10, CatalogoInicial.livros.size)
        assertTrue(CatalogoInicial.livros.all { it.hasReaderUrl })
        assertTrue(CatalogoInicial.livros.all { it.readerUrl.startsWith("https://online.anyflip.com/") })
        assertTrue(CatalogoInicial.livros.all { it.readerUrl.endsWith("/") })
        assertTrue(CatalogoInicial.livros.none { "/mobile/" in it.readerUrl })
    }

    @Test
    fun `links pertencem a publicacoes distintas`() {
        val rotas = CatalogoInicial.livros.map { it.readerUrl }
        assertEquals(rotas.size, rotas.toSet().size)
    }

    @Test
    fun `repositorio usa somente o catalogo embutido no aplicativo`() {
        val livrosCarregados = JsonBookRepository().getOfficialBooks()
        assertEquals(CatalogoInicial.livros, livrosCarregados)
    }
}
