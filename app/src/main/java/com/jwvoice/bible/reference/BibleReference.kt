package com.jwvoice.bible.reference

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
