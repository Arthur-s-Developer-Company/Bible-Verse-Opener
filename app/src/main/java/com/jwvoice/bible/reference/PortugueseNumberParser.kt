package com.jwvoice.bible.reference

/**
 * Converts spoken Portuguese number phrases (e.g., "vinte e três", "cento e dezenove")
 * and digit strings into integers.
 */
object PortugueseNumberParser {

    private val units = mapOf(
        "zero" to 0,
        "um" to 1, "uma" to 1,
        "dois" to 2, "duas" to 2,
        "tres" to 3,
        "quatro" to 4,
        "cinco" to 5,
        "seis" to 6, "meia" to 6,
        "sete" to 7,
        "oito" to 8,
        "nove" to 9,
        "dez" to 10,
        "onze" to 11,
        "doze" to 12,
        "treze" to 13,
        "quatorze" to 14, "catorze" to 14,
        "quinze" to 15,
        "dezesseis" to 16, "dezasseis" to 16,
        "dezessete" to 17, "dezassete" to 17,
        "dezoito" to 18,
        "dezenove" to 19, "dezanove" to 19
    )

    private val tens = mapOf(
        "vinte" to 20,
        "trinta" to 30,
        "quarenta" to 40,
        "cinquenta" to 50,
        "sessenta" to 60,
        "setenta" to 70,
        "oitenta" to 80,
        "noventa" to 90
    )

    private val hundreds = mapOf(
        "cem" to 100,
        "cento" to 100,
        "duzentos" to 200
    )

    private val ordinals = mapOf(
        "primeiro" to 1, "primeira" to 1,
        "segundo" to 2, "segunda" to 2,
        "terceiro" to 3, "terceira" to 3
    )

    fun isNumberWord(token: String): Boolean {
        return token.toIntOrNull() != null ||
            units.containsKey(token) ||
            tens.containsKey(token) ||
            hundreds.containsKey(token) ||
            ordinals.containsKey(token)
    }

    /**
     * Parses the number starting at [startIndex] and returns (value, nextIndex),
     * or null if no number starts there. Parts of one number must be joined by "e":
     * "vinte e três" is 23, while "vinte três" is 20 followed by 3.
     */
    fun parseAt(tokens: List<String>, startIndex: Int): Pair<Int, Int>? {
        val first = tokens.getOrNull(startIndex) ?: return null
        var next = startIndex + 1

        (first.toIntOrNull() ?: ordinals[first] ?: units[first])?.let { return it to next }

        var total = tens[first] ?: hundreds[first] ?: return null

        fun addAfterE(values: Map<String, Int>): Boolean {
            if (tokens.getOrNull(next) != "e") return false
            val value = values[tokens.getOrNull(next + 1)] ?: return false
            total += value
            next += 2
            return true
        }

        val oneToNine = units.filterValues { it in 1..9 }
        if (first in tens) {
            addAfterE(oneToNine)
        } else if (first != "cem") {
            if (addAfterE(tens)) addAfterE(oneToNine) else addAfterE(units)
        }
        return total to next
    }
}
