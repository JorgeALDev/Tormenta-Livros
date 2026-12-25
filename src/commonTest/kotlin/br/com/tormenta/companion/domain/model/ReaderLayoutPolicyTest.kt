package br.com.tormenta.companion.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReaderLayoutPolicyTest {
    @Test
    fun `classifica larguras de celular tablet desktop e tela grande`() {
        assertEquals(ReaderWindowSize.COMPACT, ReaderLayoutPolicy.windowSize(390f))
        assertEquals(ReaderWindowSize.MEDIUM, ReaderLayoutPolicy.windowSize(720f))
        assertEquals(ReaderWindowSize.EXPANDED, ReaderLayoutPolicy.windowSize(1024f))
        assertEquals(ReaderWindowSize.LARGE, ReaderLayoutPolicy.windowSize(1920f))
    }

    @Test
    fun `habilita leitura dividida somente com largura e altura uteis`() {
        assertFalse(ReaderLayoutPolicy.supportsSplitView(599f, 900f))
        assertFalse(ReaderLayoutPolicy.supportsSplitView(839f, 900f))
        assertFalse(ReaderLayoutPolicy.supportsSplitView(965f, 900f))
        assertFalse(ReaderLayoutPolicy.supportsSplitView(1200f, 479f))
        assertTrue(ReaderLayoutPolicy.supportsSplitView(966f, 480f))
        assertEquals(1, ReaderLayoutPolicy.maxVisibleReaders(390f, 840f))
        assertEquals(1, ReaderLayoutPolicy.maxVisibleReaders(900f, 420f))
        assertEquals(1, ReaderLayoutPolicy.maxVisibleReaders(965f, 900f))
        assertEquals(2, ReaderLayoutPolicy.maxVisibleReaders(966f, 900f))
        assertEquals(2, ReaderLayoutPolicy.maxVisibleReaders(1920f, 1080f))
    }

    @Test
    fun `limita a proporcao da divisao para preservar os dois leitores`() {
        assertEquals(0.35f, ReaderLayoutPolicy.clampSplitProportion(0.1f))
        assertEquals(0.5f, ReaderLayoutPolicy.clampSplitProportion(0.5f))
        assertEquals(0.65f, ReaderLayoutPolicy.clampSplitProportion(0.9f))
    }
}
