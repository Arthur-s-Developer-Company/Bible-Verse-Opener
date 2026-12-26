package com.jwvoice.bible.reference

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BibleReferenceParserTest {

    @Test
    fun `parses spoken Joao 3 16 to nwtsty Portuguese URL`() {
        val ref = BibleReferenceParser.parse("abra em joão capítulo três versículo dezesseis")
        assertNotNull(ref)
        assertEquals(43, ref!!.book.number)
        assertEquals(3, ref.chapter)
        assertEquals(16, ref.verseStart)
        assertNull(ref.verseEnd)
        assertEquals("João 3:16", ref.displayTitle)
        assertEquals(
            "https://www.jw.org/finder?srcid=jwlshare&wtlocale=T&prefer=lang&bible=043003016&pub=nwtsty".replace("043", "43"),
            ref.toJwLibraryUrl()
        )
    }

    @Test
    fun `parses verse range in numbered book`() {
        val ref = BibleReferenceParser.parse("primeiro coríntios treze quatro a sete")
        assertNotNull(ref)
        assertEquals(46, ref!!.book.number)
        assertEquals(13, ref.chapter)
        assertEquals(4, ref.verseStart)
        assertEquals(7, ref.verseEnd)
        assertEquals("1 Coríntios 13:4–7", ref.displayTitle)
        assertEquals(
            "https://www.jw.org/finder?srcid=jwlshare&wtlocale=T&prefer=lang&bible=46013004-46013007&pub=nwtsty",
            ref.toJwLibraryUrl()
        )
    }

    @Test
    fun `parses chapter only and defaults verse to 1`() {
        val ref = BibleReferenceParser.parse("salmo vinte e três")
        assertNotNull(ref)
        assertEquals(19, ref!!.book.number)
        assertEquals(23, ref.chapter)
        assertEquals(1, ref.verseStart)
        assertEquals(
            "https://www.jw.org/finder?srcid=jwlshare&wtlocale=T&prefer=lang&bible=19023001&pub=nwtsty",
            ref.toJwLibraryUrl()
        )
    }

    @Test
    fun `parses compound numbers like Salmos 119 105`() {
        val ref = BibleReferenceParser.parse("salmos cento e dezenove versículo cento e cinco")
        assertNotNull(ref)
        assertEquals(19, ref!!.book.number)
        assertEquals(119, ref.chapter)
        assertEquals(105, ref.verseStart)
    }

    @Test
    fun `parses single chapter book Judas 5`() {
        val ref = BibleReferenceParser.parse("judas cinco")
        assertNotNull(ref)
        assertEquals(65, ref!!.book.number)
        assertEquals(1, ref.chapter)
        assertEquals(5, ref.verseStart)
        assertEquals("Judas 5", ref.displayTitle)
    }

    @Test
    fun `parses Revelacao alias for Apocalipse`() {
        val ref = BibleReferenceParser.parse("revelação vinte e um quatro")
        assertNotNull(ref)
        assertEquals(66, ref!!.book.number)
        assertEquals(21, ref.chapter)
        assertEquals(4, ref.verseStart)
        assertEquals("Apocalipse 21:4", ref.displayTitle)
    }

    @Test
    fun `returns null when no chapter or verse is spoken`() {
        assertNull(BibleReferenceParser.parse("mateus"))
        assertNull(BibleReferenceParser.parse("olá tudo bem"))
    }

    @Test
    fun `keeps numbers without e apart`() {
        val ref = BibleReferenceParser.parse("salmo vinte três")
        assertEquals(20, ref!!.chapter)
        assertEquals(3, ref.verseStart)
    }

    @Test
    fun `parses spoken range with ate`() {
        val ref = BibleReferenceParser.parse("joão três dezesseis até dezoito")
        assertEquals("João 3:16–18", ref!!.displayTitle)
    }
}
