package br.com.tormenta.companion.domain.service

import kotlin.random.Random

/** Resultado de uma rolagem, com total e memória dos dados lançados. */
data class DiceResult(
    val total: Int,
    val breakdown: String
)

/**
 * Interpretador pequeno e independente da interface para expressões comuns de RPG.
 * Exemplos: d20, 2d6+3, 1d8+1d6-2 e 4d6.
 * Limites conservadores evitam entradas acidentais excessivamente grandes.
 */
object DiceRoller {
    private val term = Regex("""([+-]?)(?:(\d*)d(4|6|8|10|12|20|100)|(\d+))""")
    private val allowedSides = setOf(4, 6, 8, 10, 12, 20, 100)
    private const val MAX_DICE = 60
    private const val MAX_ABSOLUTE_MODIFIER = 100_000
    private const val MAX_TERMS = 24

    fun roll(
        expression: String,
        nextInt: (from: Int, until: Int) -> Int = { from, until -> Random.nextInt(from, until) }
    ): DiceResult? {
        val normalized = expression.replace("\\s+".toRegex(), "").lowercase()
        if (normalized.isBlank()) return null

        val matches = term.findAll(normalized).toList()
        if (matches.isEmpty() || matches.size > MAX_TERMS) return null

        var cursor = 0
        var total = 0L
        var diceCount = 0
        val details = mutableListOf<String>()

        for ((index, match) in matches.withIndex()) {
            if (match.range.first != cursor) return null
            val groups = match.groups
            val signText = groups[1]?.value.orEmpty()
            if (index == 0 && signText.isNotEmpty()) return null
            if (index > 0 && signText.isEmpty()) return null

            val sign = if (signText == "-") -1 else 1
            val sidesText = groups[3]?.value

            if (sidesText != null) {
                val amount = groups[2]?.value?.ifBlank { "1" }?.toIntOrNull() ?: return null
                val sides = sidesText.toIntOrNull() ?: return null
                if (amount !in 1..30 || sides !in allowedSides) return null
                diceCount += amount
                if (diceCount > MAX_DICE) return null

                val rolls = List(amount) {
                    val value = nextInt(1, sides + 1)
                    if (value !in 1..sides) return null
                    value
                }
                total += rolls.sum().toLong() * sign
                details += "${if (sign < 0) "-" else ""}${amount}d$sides [${rolls.joinToString(", ")}]"
            } else {
                val value = groups[4]?.value?.toIntOrNull() ?: return null
                if (value !in 0..MAX_ABSOLUTE_MODIFIER) return null
                total += value.toLong() * sign
                details += "${if (sign < 0) "-" else "+"}$value"
            }

            if (total !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) return null
            cursor = match.range.last + 1
        }

        if (cursor != normalized.length) return null
        return DiceResult(total.toInt(), details.joinToString("  "))
    }
}
