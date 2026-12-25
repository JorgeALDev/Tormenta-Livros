package br.com.tormenta.companion.browser

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NavigationPolicyTest {
    private val allowedPrefix = "https://online.anyflip.com/jbukt/ljji/"

    @Test
    fun `sessao antiga nao restaura rota mobile do AnyFlip`() {
        val urlAntiga = "https://online.anyflip.com/jbukt/ljji/mobile/index.html#page=12"
        assertTrue(NavigationPolicy.isInsideBook(urlAntiga, allowedPrefix))
        assertTrue(NavigationPolicy.isLegacyMobileReaderRoute(urlAntiga))
        assertFalse(NavigationPolicy.shouldRestoreLastUrl(urlAntiga, allowedPrefix))
    }

    @Test
    fun `sessao restaura uma rota de desktop dentro do mesmo livro`() {
        val urlDesktop = "https://online.anyflip.com/jbukt/ljji/#page=12"
        assertTrue(NavigationPolicy.shouldRestoreLastUrl(urlDesktop, allowedPrefix))
    }

    @Test
    fun `sessao nao restaura endereco de outra publicacao`() {
        val urlDeOutroLivro = "https://online.anyflip.com/arbyd/nccd/"
        assertFalse(NavigationPolicy.shouldRestoreLastUrl(urlDeOutroLivro, allowedPrefix))
    }
}
