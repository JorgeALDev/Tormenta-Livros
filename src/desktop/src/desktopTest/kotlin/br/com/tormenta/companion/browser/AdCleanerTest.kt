package br.com.tormenta.companion.browser

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AdCleanerTest {
    @Test
    fun blocksKnownAdvertisingDomains() {
        assertTrue(AdCleaner.shouldBlockResource("https://pagead2.googlesyndication.com/pagead/js/adsbygoogle.js"))
        assertTrue(AdCleaner.shouldBlockResource("https://static.doubleclick.net/example.js"))
        assertTrue(AdCleaner.shouldBlockResource("https://www.google.com/pagead/example"))
    }

    @Test
    fun allowsBookPublicationResources() {
        assertFalse(AdCleaner.shouldBlockResource("https://online.anyflip.com/jbukt/ljji/files/mobile/1.jpg"))
        assertFalse(AdCleaner.shouldBlockResource("https://online.anyflip.com/arbyd/nccd/files/page.js"))
    }
}
