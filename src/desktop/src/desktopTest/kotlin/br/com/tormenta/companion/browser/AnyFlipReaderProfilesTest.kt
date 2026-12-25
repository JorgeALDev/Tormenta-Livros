package br.com.tormenta.companion.browser

import br.com.tormenta.companion.data.local.CatalogoInicial
import java.net.URI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class AnyFlipReaderProfilesTest {

    @Test
    fun `minime trial is applied only to the two approved test publications`() {
        val baseUrl = "https://online.anyflip.com/jbukt/ljji/"
        val threatsUrl = "https://online.anyflip.com/arbyd/nccd/"
        val atlasUrl = "https://online.anyflip.com/ntfeh/tpky/"

        assertEquals(
            "https://online.anyflip.com/jbukt/ljji/?alwaysMinimeStyle=true",
            AnyFlipReaderProfiles.applyMinimeStyleTrial("livro-base", baseUrl, enabled = true)
        )
        assertEquals(
            "https://online.anyflip.com/arbyd/nccd/?alwaysMinimeStyle=true",
            AnyFlipReaderProfiles.applyMinimeStyleTrial("ameacas-de-arton", threatsUrl, enabled = true)
        )
        assertEquals(
            atlasUrl,
            AnyFlipReaderProfiles.applyMinimeStyleTrial("atlas-de-arton", atlasUrl, enabled = true)
        )
    }

    @Test
    fun `minime trial preserves unrelated query parameters and fragments`() {
        val url = "https://online.anyflip.com/jbukt/ljji/?pageIndex=10#viewer"
        assertEquals(
            "https://online.anyflip.com/jbukt/ljji/?pageIndex=10&alwaysMinimeStyle=true#viewer",
            AnyFlipReaderProfiles.applyMinimeStyleTrial("livro-base", url, enabled = true)
        )
    }

    @Test
    fun `normal launch removes stale minime parameter from a restored url`() {
        val url = "https://online.anyflip.com/jbukt/ljji/?pageIndex=10&alwaysMinimeStyle=true"
        assertEquals(
            "https://online.anyflip.com/jbukt/ljji/?pageIndex=10",
            AnyFlipReaderProfiles.applyMinimeStyleTrial("livro-base", url, enabled = false)
        )
    }

    @Test
    fun `todas as publicacoes do catalogo possuem perfil de integracao`() {
        val books = CatalogoInicial.livros
        val profiles = AnyFlipReaderProfiles.registeredProfiles()

        assertEquals(books.size, profiles.size)
        assertEquals(books.map { it.id }.toSet(), profiles.map { it.bookId }.toSet())

        books.forEach { book ->
            val profile = AnyFlipReaderProfiles.forBook(book)
            assertEquals(book.id, profile.bookId)
            assertEquals(URI(book.readerUrl).path.let { if (it.endsWith('/')) it else "$it/" }, profile.publicationPath)
            assertTrue(profile.templateHint == "auto")
        }
    }
}
