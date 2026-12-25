package br.com.tormenta.companion.domain.service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import br.com.tormenta.companion.data.local.CatalogoInicial

class ReaderNavigationPolicyTest {
    private val bookPrefix = "https://online.anyflip.com/jbukt/ljji/"

    @Test
    fun `gera prefixo da publicacao AnyFlip`() {
        assertEquals(bookPrefix, ReaderNavigationPolicy.publicationPrefix("https://online.anyflip.com/jbukt/ljji/#page=12"))
    }

    @Test
    fun `permite rotas internas da mesma publicacao`() {
        assertTrue(ReaderNavigationPolicy.isInsidePublication("https://online.anyflip.com/jbukt/ljji/mobile/index.html#page=12", bookPrefix))
        assertTrue(ReaderNavigationPolicy.isInsidePublication("https://online.anyflip.com/jbukt/ljji/assets/page.js", bookPrefix))
        assertTrue(ReaderNavigationPolicy.isInsidePublication("https://online.anyflip.com/jbukt/ljji2/", bookPrefix).not())
    }

    @Test
    fun `bloqueia dominio externo subdominio e outra publicacao`() {
        assertFalse(ReaderNavigationPolicy.isInsidePublication("https://example.com/jbukt/ljji/", bookPrefix))
        assertFalse(ReaderNavigationPolicy.isInsidePublication("https://online.anyflip.com.evil.test/jbukt/ljji/", bookPrefix))
        assertFalse(ReaderNavigationPolicy.isInsidePublication("https://online.anyflip.com/arbyd/nccd/", bookPrefix))
        assertFalse(ReaderNavigationPolicy.isInsidePublication("http://online.anyflip.com/jbukt/ljji/", bookPrefix))
    }

    @Test
    fun `rejeita esquema invalido porta e credenciais`() {
        assertNull(ReaderNavigationPolicy.publicationPrefix("javascript:alert(1)"))
        assertNull(ReaderNavigationPolicy.publicationPrefix("http://online.anyflip.com/jbukt/ljji/"))
        assertNull(ReaderNavigationPolicy.publicationPrefix("https://user@online.anyflip.com/jbukt/ljji/"))
        assertNull(ReaderNavigationPolicy.publicationPrefix("https://online.anyflip.com:8443/jbukt/ljji/"))
    }

    @Test
    fun `todos os livros cadastrados pertencem a publicacoes permitidas`() {
        CatalogoInicial.livros.forEach { book ->
            val prefix = ReaderNavigationPolicy.publicationPrefix(book.readerUrl)
            assertTrue(prefix != null, "Prefixo inválido para ${book.id}")
            assertTrue(
                ReaderNavigationPolicy.isInsidePublication(book.readerUrl, prefix!!),
                "URL inicial bloqueada para ${book.id}"
            )
        }
    }

    @Test
    fun `bloqueia caminhos com traversal ou separadores codificados`() {
        assertFalse(
            ReaderNavigationPolicy.isInsidePublication(
                "https://online.anyflip.com/jbukt/ljji/../nccd/",
                bookPrefix
            )
        )
        assertFalse(
            ReaderNavigationPolicy.isInsidePublication(
                "https://online.anyflip.com/jbukt/ljji/%2e%2e/nccd/",
                bookPrefix
            )
        )
        assertFalse(
            ReaderNavigationPolicy.isInsidePublication(
                "https://online.anyflip.com/jbukt/ljji%2f..%2fnccd/",
                bookPrefix
            )
        )
        assertFalse(
            ReaderNavigationPolicy.isInsidePublication(
                "https://online.anyflip.com/jbukt/ljji/%252e%252e/nccd/",
                bookPrefix
            )
        )
    }

    @Test
    fun `popups e navegacao externa sao sempre negados`() {
        assertFalse(ReaderNavigationPolicy.allowNewWindow())
        assertTrue(
            ReaderNavigationPolicy.shouldBlockNavigation(
                "https://example.com/fora/",
                bookPrefix,
                isMainFrame = true,
                userGesture = false
            )
        )
        assertFalse(
            ReaderNavigationPolicy.shouldBlockNavigation(
                "https://online.anyflip.com/jbukt/ljji/assets/page.js",
                bookPrefix,
                isMainFrame = false,
                userGesture = false
            )
        )
        assertFalse(
            ReaderNavigationPolicy.shouldBlockNavigation(
                "https://video-cdn.example/content-frame/",
                bookPrefix,
                isMainFrame = false,
                userGesture = false
            )
        )
        assertTrue(
            ReaderNavigationPolicy.shouldBlockNavigation(
                "https://example.com/fora/",
                bookPrefix,
                isMainFrame = false,
                userGesture = true
            )
        )
    }
}
