package br.com.tormenta.companion.domain.service

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReaderAdPolicyTest {
    @Test
    fun `bloqueia dominios conhecidos de publicidade`() {
        assertTrue(ReaderAdPolicy.shouldBlockResource("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(ReaderAdPolicy.shouldBlockResource("https://static.doubleclick.net/example.js"))
        assertTrue(ReaderAdPolicy.shouldBlockResource("https://www.google.com/pagead/example"))
        assertTrue(ReaderAdPolicy.shouldBlockResource("https://googleadservices.com/pagead/conversion.js"))
        assertTrue(ReaderAdPolicy.shouldBlockResource("https://adservice.google.com/pagead/ads"))
        assertTrue(ReaderAdPolicy.shouldBlockResource("https://partner.googleadservices.com/pagead/conversion"))
        assertTrue(ReaderAdPolicy.shouldBlockResource("https://aax.amazon-adsystem.com/e/dtb/bid"))
        assertTrue(ReaderAdPolicy.shouldBlockResource("https://static.criteo.com/example.js"))
    }

    @Test
    fun `permite recursos dos livros e dominios comuns`() {
        assertFalse(ReaderAdPolicy.shouldBlockResource("https://online.anyflip.com/jbukt/ljji/files/mobile/1.jpg"))
        assertFalse(ReaderAdPolicy.shouldBlockResource("https://online.anyflip.com/arbyd/nccd/files/page.js"))
        assertFalse(ReaderAdPolicy.shouldBlockResource("https://fonts.googleapis.com/css?family=Roboto"))
        assertFalse(ReaderAdPolicy.shouldBlockResource("https://www.google.com/search?q=tormenta"))
    }

    @Test
    fun `script remove apenas identidade explicita e diagnostica slots vazios`() {
        val script = ReaderAdPolicy.cleanupScript
        assertTrue(script.contains("isExplicitAdElement"))
        assertTrue(script.contains("hasAdMetadata"))
        assertTrue(script.contains("protectedContentSelector"))
        assertTrue(script.contains("containsFlipbook(element)"))
        assertTrue(script.contains("reportDiagnostics"))
        assertTrue(script.contains("adDiagnostics"))
        assertTrue(script.contains("hasNearbyCloseControl"))
        assertTrue(script.contains("emptyLightSlot"))
        assertTrue(script.contains("MutationObserver"))
        assertTrue(script.contains("disconnect: function"))
        assertFalse(script.contains("hasBottomOverlay"))
        // A proteção do livro não pode impedir previamente a avaliação de anúncio explícito.
        assertFalse(script.contains("if (belongsToFlipbook(element) || containsFlipbook(element)"))
    }

}
