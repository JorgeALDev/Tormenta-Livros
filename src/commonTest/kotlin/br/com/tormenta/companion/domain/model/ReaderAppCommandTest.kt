package br.com.tormenta.companion.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReaderAppCommandTest {
    @Test
    fun `comandos do aplicativo nao duplicam os controles nativos do AnyFlip`() {
        val commands = ReaderAppCommand.entries
        assertFalse(commands.any { it.name.contains("BOOKMARK") })
        assertTrue(ReaderAppCommand.LIBRARY in commands)
        assertTrue(ReaderAppCommand.DUPLICATE_SESSION in commands)
        assertTrue(ReaderAppCommand.TOGGLE_SPLIT in commands)
        assertTrue(ReaderAppCommand.ANNOTATE_PAGE in commands)
        assertTrue(ReaderAppCommand.SETTINGS in commands)
    }

    @Test
    fun `mesma lista de comandos e usada pelas duas plataformas`() {
        assertEquals(
            listOf(
                "LIBRARY",
                "DUPLICATE_SESSION",
                "CHOOSE_SECONDARY",
                "TOGGLE_SPLIT",
                "ANNOTATE_PAGE",
                "SHOW_ANNOTATIONS",
                "TOGGLE_FOCUS",
                "TOGGLE_FULLSCREEN",
                "SETTINGS",
                "ABOUT"
            ),
            ReaderAppCommand.entries.map { it.name }
        )
    }
}
