package com.jwvoice.bible.jwIntegration

import com.jwvoice.bible.PortugueseNumberParser
import java.text.Normalizer

data class BibleReference(
    val book: BibleBook,
    val chapter: Int,
    val verseStart: Int,
    val verseEnd: Int? = null
) {
    val displayTitle: String
        get() = buildString {
            append(book.name)
            append(" ")
            if (!book.isSingleChapter) {
                append(chapter)
                append(":")
            }
            append(verseStart)
            if (verseEnd != null && verseEnd > verseStart) {
                append("–")
                append(verseEnd)
            }
        }

    /**
     * Generates the official JW Library / jw.org finder URL for the
     * Portuguese (Brazil) New World Translation Study Edition (`nwtsty`).
     */
    fun toJwLibraryUrl(): String {
        val startCode = formatBibleCode(book.number, chapter, verseStart)
        val bibleParam = if (verseEnd != null && verseEnd > verseStart) {
            val endCode = formatBibleCode(book.number, chapter, verseEnd)
            "$startCode-$endCode"
        } else {
            startCode
        }
        return "https://www.jw.org/finder?srcid=jwlshare&wtlocale=T&prefer=lang&bible=$bibleParam&pub=nwtsty"
    }

    companion object {
        fun formatBibleCode(book: Int, chapter: Int, verse: Int): String {
            return "%02d%03d%03d".format(book, chapter, verse)
        }
    }
}

object BibleReferenceParser {

    private val fillerWords = setOf(
        "abra", "abrir", "abre", "leia", "ler", "por", "favor", "em", "na", "no",
        "livro", "de", "do", "da", "dos", "das", "o", "a", "os", "as",
        "capitulo", "cap", "versiculo", "versiculos", "verso", "versos", "ver"
    )

    private val rangeConnectors = setOf("a", "ate", "ao")

    fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input.lowercase(), Normalizer.Form.NFD)
        val noAccents = decomposed.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        return noAccents
            .replace(Regex("[:.,;!?\\-–—/]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun parse(rawInput: String): BibleReference? {
        val normalized = normalize(rawInput)
        if (normalized.isBlank()) return null

        val rawTokens = normalized.split(" ").filter { it.isNotBlank() }
        if (rawTokens.isEmpty()) return null

        // Convert leading ordinal/number prefix if part of a numbered book (e.g. "primeiro joao")
        val tokens = normalizeNumberedBookPrefixes(rawTokens)

        val bookMatch = findBook(tokens) ?: return null
        val (book, afterBookIndex) = bookMatch

        // Extract numbers after the book name, skipping connector/filler words like "capitulo", "versiculo"
        val numbers = mutableListOf<Int>()
        var idx = afterBookIndex
        var lastWasRangeConnector = false
        var hasRange = false

        while (idx < tokens.size && numbers.size < 3) {
            val token = tokens[idx]
            if (token in rangeConnectors && numbers.size >= 2) {
                lastWasRangeConnector = true
                idx++
                continue
            }
            if (token in fillerWords || token == "e") {
                if (token == "e" && numbers.size >= 2) {
                    lastWasRangeConnector = true
                }
                idx++
                continue
            }

            val parsed = PortugueseNumberParser.parseAt(tokens, idx)
            if (parsed != null) {
                val (value, nextIdx) = parsed
                if (value > 0) {
                    if (lastWasRangeConnector && numbers.size == 2) {
                        hasRange = true
                    }
                    numbers.add(value)
                }
                lastWasRangeConnector = false
                idx = nextIdx
            } else {
                lastWasRangeConnector = false
                idx++
            }
        }

        if (numbers.isEmpty()) return null

        return if (book.isSingleChapter) {
            when (numbers.size) {
                1 -> BibleReference(book, chapter = 1, verseStart = numbers[0])
                2 -> {
                    if (numbers[0] == 1 && !hasRange) {
                        BibleReference(book, chapter = 1, verseStart = numbers[1])
                    } else {
                        BibleReference(book, chapter = 1, verseStart = numbers[0], verseEnd = numbers[1])
                    }
                }
                else -> BibleReference(book, chapter = 1, verseStart = numbers[1], verseEnd = numbers[2])
            }
        } else {
            val chapter = numbers[0].coerceIn(1, 150)
            val verseStart = numbers.getOrNull(1)?.coerceIn(1, 176) ?: 1
            val verseEnd = numbers.getOrNull(2)?.takeIf { it > verseStart }?.coerceIn(1, 176)
            BibleReference(book, chapter, verseStart, verseEnd)
        }
    }

    private fun normalizeNumberedBookPrefixes(tokens: List<String>): List<String> {
        val result = tokens.toMutableList()
        for (i in 0 until result.size - 1) {
            val mapped = when (result[i]) {
                "primeiro", "primeira", "um" -> "1"
                "segundo", "segunda", "dois", "duas" -> "2"
                "terceiro", "terceira", "tres" -> "3"
                else -> null
            }
            if (mapped != null) {
                val next = result[i + 1]
                if (next in setOf("samuel", "reis", "cronicas", "corintios", "tessalonicenses", "timoteo", "pedro", "joao")) {
                    result[i] = mapped
                }
            }
        }
        return result
    }

    private fun findBook(tokens: List<String>): Pair<BibleBook, Int>? {
        // 1. Exact alias match (sliding window up to 4 words, preferring longer matches)
        for (start in tokens.indices) {
            for (len in minOf(4, tokens.size - start) downTo 1) {
                val candidate = tokens.subList(start, start + len).joinToString(" ")
                for (book in BibleCatalog.books) {
                    if (book.aliases.any { it == candidate }) {
                        return book to (start + len)
                    }
                }
            }
        }

        // 2. Fuzzy match for slightly misrecognized single-word or numbered book names
        var bestBook: BibleBook? = null
        var bestEndIndex = -1
        var bestDistance = Int.MAX_VALUE

        for (start in tokens.indices) {
            if (tokens[start] in fillerWords || PortugueseNumberParser.isNumberWord(tokens[start])) {
                continue
            }
            for (len in minOf(2, tokens.size - start) downTo 1) {
                val candidate = tokens.subList(start, start + len).joinToString(" ")
                if (candidate.length < 4) continue
                for (book in BibleCatalog.books) {
                    for (alias in book.aliases) {
                        if (alias.length < 4) continue
                        val dist = levenshtein(candidate, alias)
                        val maxAllowed = if (alias.length >= 7) 2 else 1
                        if (dist <= maxAllowed && dist < bestDistance) {
                            bestDistance = dist
                            bestBook = book
                            bestEndIndex = start + len
                        }
                    }
                }
            }
        }

        return if (bestBook != null) bestBook to bestEndIndex else null
    }

    private fun levenshtein(a: String, b: String): Int {
        val dp = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = dp[0]
            dp[0] = i
            for (j in 1..b.length) {
                val temp = dp[j]
                dp[j] = if (a[i - 1] == b[j - 1]) {
                    prev
                } else {
                    1 + minOf(prev, dp[j], dp[j - 1])
                }
                prev = temp
            }
        }
        return dp[b.length]
    }
}
