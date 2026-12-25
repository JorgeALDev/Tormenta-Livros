package br.com.tormenta.companion.data.local

import br.com.tormenta.companion.domain.model.ReaderAnnotation
import br.com.tormenta.companion.domain.model.ReaderBookmark
import br.com.tormenta.companion.domain.model.ReaderPersonalData
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals

class JsonReaderPersonalDataRepositoryTest {
    @Test
    fun `favoritos e anotacoes sao persistidos por livro e pagina`() {
        val directory = Files.createTempDirectory("tormenta-reader-data-test").toFile()
        try {
            val repository = JsonReaderPersonalDataRepository(directory)
            val data = ReaderPersonalData(
                bookmarks = listOf(
                    ReaderBookmark(
                        id = "bookmark-1",
                        bookId = "livro-base",
                        pageNumber = 42,
                        pageLabel = "42 / 407",
                        createdAtEpochMillis = 1_700_000_000_000L
                    )
                ),
                annotations = listOf(
                    ReaderAnnotation(
                        id = "annotation-1",
                        bookId = "livro-base",
                        pageNumber = 42,
                        pageLabel = "42 / 407",
                        text = "Consultar esta regra durante a sessão.",
                        createdAtEpochMillis = 1_700_000_000_000L
                    )
                )
            )

            repository.save(data)

            assertEquals(data, repository.load())
        } finally {
            directory.deleteRecursively()
        }
    }
}
