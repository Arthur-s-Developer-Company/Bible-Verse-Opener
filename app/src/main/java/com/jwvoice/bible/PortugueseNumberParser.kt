package com.jwvoice.bible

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
     * Parses a sequence of normalized tokens starting at [startIndex] into a number
     * and returns (value, nextIndex), or null if no number starts at [startIndex].
     */
    fun parseAt(tokens: List<String>, startIndex: Int): Pair<Int, Int>? {
        if (startIndex >= tokens.size) return null
        val first = tokens[startIndex]

        // Direct integer token (e.g. "16")
        first.toIntOrNull()?.let { num ->
            return num to (startIndex + 1)
        }

        // Ordinal prefix (e.g. "primeiro", "segunda")
        ordinals[first]?.let { ord ->
            return ord to (startIndex + 1)
        }

        var total = 0
        var idx = startIndex
        var consumedAny = false

        // Optional hundreds
        hundreds[tokens.getOrNull(idx)]?.let { h ->
            total += h
            idx++
            consumedAny = true
            if (tokens.getOrNull(idx) == "e") {
                idx++
            }
        }

        // Optional tens
        tens[tokens.getOrNull(idx)]?.let { t ->
            total += t
            idx++
            consumedAny = true
            if (tokens.getOrNull(idx) == "e") {
                idx++
            }
        }

        // Optional units (0..19)
        units[tokens.getOrNull(idx)]?.let { u ->
            total += u
            idx++
            consumedAny = true
        }

        if (!consumedAny) return null
        // Avoid dangling "e" if nothing followed it
        if (idx > startIndex && tokens[idx - 1] == "e") {
            idx--
        }
        return total to idx
    }
}
