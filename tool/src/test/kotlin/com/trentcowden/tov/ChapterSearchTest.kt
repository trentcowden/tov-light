package com.trentcowden.tov

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChapterSearchTest {

    // A realistic slice of the Bible's chapter list, in Bible order.
    private val books = listOf(
        "Genesis" to 50, "Exodus" to 40, "Psalm" to 150, "Proverbs" to 31,
        "Song of Solomon" to 8, "Philippians" to 4, "John" to 21,
        "1 Corinthians" to 16, "2 Corinthians" to 13, "1 John" to 5, "Jude" to 1,
    )
    private val chapters = books.withIndex().flatMap { (i, book) ->
        (1..book.second).map { ChapterEntry(BibleRef(i + 1, it), "${book.first} $it") }
    }

    private fun top(query: String, n: Int = 1) = searchChapters(query, chapters).take(n).map { it.label }

    @Test fun `abbreviated book and chapter`() = assertEquals(listOf("Psalm 23"), top("ps 23"))

    @Test fun `exact chapter number beats longer numbers`() =
        assertEquals(listOf("Psalm 2", "Psalm 20"), top("ps 2", 2))

    @Test fun `full reference`() = assertEquals(listOf("John 3"), top("John 3"))

    @Test fun `book name lists its chapters in order`() =
        assertEquals(listOf("Genesis 1", "Genesis 2", "Genesis 3"), top("gen", 3))

    @Test fun `john prefers John over 1 John`() = assertEquals(listOf("John 1"), top("john"))

    @Test fun `numbered books`() {
        assertEquals(listOf("1 John 3"), top("1 jn 3"))
        assertEquals(listOf("1 Corinthians 13"), top("1co13"))
        assertEquals(listOf("2 Corinthians 5"), top("2 cor 5"))
    }

    @Test fun `case and punctuation are ignored, and verse numbers are dropped`() {
        assertEquals(listOf("John 3"), top("JOHN 3:16"))
        assertEquals(listOf("Song of Solomon 2"), top("song 2"))
    }

    @Test fun `typed letters in order still match`() =
        assertEquals("Philippians 4", top("phlp 4").single())

    @Test fun `no match and blank query return nothing`() {
        assertTrue(searchChapters("zzz", chapters).isEmpty())
        assertTrue(searchChapters("   ", chapters).isEmpty())
    }

    @Test fun `a book prefix keeps each book's chapters together, in Bible order`() {
        val books = searchChapters("jo", chapters).map { it.label.substringBeforeLast(' ') }.distinct()
        assertEquals(listOf("John", "1 John"), books.take(2))
        assertEquals(21, searchChapters("jo", chapters).takeWhile { it.label.startsWith("John ") }.size)
    }
}
