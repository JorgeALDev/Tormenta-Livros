package br.com.tormenta.companion.domain.service

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DiceRollerTest {
    @Test
    fun parsesMixedDiceAndModifier() {
        val result = DiceRoller.roll("2d6 + 1d8 + 3") { from, _ -> from }
        assertEquals(6, result?.total)
    }

    @Test
    fun parsesSingleD20() {
        val result = DiceRoller.roll("d20") { _, until -> until - 1 }
        assertEquals(20, result?.total)
    }

    @Test
    fun parsesNegativeDiceAndModifiers() {
        val result = DiceRoller.roll("2d6-1d4-2") { from, _ -> from }
        assertEquals(-1, result?.total)
    }

    @Test
    fun rejectsUnsupportedOrMalformedExpression() {
        assertNull(DiceRoller.roll("1d7"))
        assertNull(DiceRoller.roll("d20 +"))
        assertNull(DiceRoller.roll("d20d6"))
        assertNull(DiceRoller.roll("+d20"))
    }
}
