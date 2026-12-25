package br.com.tormenta.companion.android

import br.com.tormenta.companion.domain.model.ReaderAnnotation
import br.com.tormenta.companion.domain.model.ReaderBookmark
import br.com.tormenta.companion.domain.model.ReaderPersonalData
import br.com.tormenta.companion.domain.model.SavedBrowserTab
import br.com.tormenta.companion.domain.model.SavedSession
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidSessionSerializationTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun sessionRestoresTwoIndependentReaderPanes() {
        val expected = SavedSession(
            tabs = listOf(
                SavedBrowserTab("session-a", "livro-base", lastPage = 25, lastPageLabel = "25-26/407"),
                SavedBrowserTab("session-b", "ameacas-de-arton", lastPage = 9, lastPageLabel = "9/300")
            ),
            activeTabId = "session-a",
            secondaryTabId = "session-b",
            splitView = true
        )
        val restored = json.decodeFromString<SavedSession>(json.encodeToString(expected))
        assertEquals(expected, restored)
    }

    @Test
    fun readerPersonalDataPersistsFavoritesAndAnnotations() {
        val expected = ReaderPersonalData(
            bookmarks = listOf(ReaderBookmark("bookmark-1", "livro-base", 25, "25", 100L)),
            annotations = listOf(ReaderAnnotation("note-1", "livro-base", 25, "25", "Consultar esta regra", 100L, 110L))
        )
        val restored = json.decodeFromString<ReaderPersonalData>(json.encodeToString(expected))
        assertEquals(expected, restored)
    }

    @Test
    fun legacySessionWithoutMobileFieldsStillRestores() {
        val legacy = """{"tabs":[{"id":"old","bookId":"livro-base","lastUrl":"https://online.anyflip.com/jbukt/ljji/"}],"activeTabId":"old"}"""
        val restored = json.decodeFromString<SavedSession>(legacy)
        assertEquals("old", restored.activeTabId)
        assertEquals(null, restored.secondaryTabId)
        assertEquals(false, restored.splitView)
        assertEquals(null, restored.tabs.single().lastPage)
    }
}
