package com.trentcowden.tov

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ChapterSearchTest {

    // The whole Bible, since whether a match is clear depends on every other book.
    private val books = listOf(
        "Genesis" to 50, "Exodus" to 40, "Leviticus" to 27, "Numbers" to 36, "Deuteronomy" to 34,
        "Joshua" to 24, "Judges" to 21, "Ruth" to 4, "1 Samuel" to 31, "2 Samuel" to 24,
        "1 Kings" to 22, "2 Kings" to 25, "1 Chronicles" to 29, "2 Chronicles" to 36,
        "Ezra" to 10, "Nehemiah" to 13, "Esther" to 10, "Job" to 42, "Psalm" to 150,
        "Proverbs" to 31, "Ecclesiastes" to 12, "Song of Solomon" to 8, "Isaiah" to 66,
        "Jeremiah" to 52, "Lamentations" to 5, "Ezekiel" to 48, "Daniel" to 12, "Hosea" to 14,
        "Joel" to 3, "Amos" to 9, "Obadiah" to 1, "Jonah" to 4, "Micah" to 7, "Nahum" to 3,
        "Habakkuk" to 3, "Zephaniah" to 3, "Haggai" to 2, "Zechariah" to 14, "Malachi" to 4,
        "Matthew" to 28, "Mark" to 16, "Luke" to 24, "John" to 21, "Acts" to 28, "Romans" to 16,
        "1 Corinthians" to 16, "2 Corinthians" to 13, "Galatians" to 6, "Ephesians" to 6,
        "Philippians" to 4, "Colossians" to 4, "1 Thessalonians" to 5, "2 Thessalonians" to 3,
        "1 Timothy" to 6, "2 Timothy" to 4, "Titus" to 3, "Philemon" to 1, "Hebrews" to 13,
        "James" to 5, "1 Peter" to 5, "2 Peter" to 3, "1 John" to 5, "2 John" to 1, "3 John" to 1,
        "Jude" to 1, "Revelation" to 22,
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
        assertEquals(listOf("Joshua", "Job", "Joel", "Jonah", "John", "1 John"), books.take(6))
        assertEquals(21, searchChapters("jo", chapters).dropWhile { !it.label.startsWith("John ") }
            .takeWhile { it.label.startsWith("John ") }.size)
    }

    private fun found(query: String): String =
        when (val outcome = resolveSearch(query, chapters)) {
            is SearchOutcome.Found -> outcome.chapter.label
            is SearchOutcome.Several -> "several: ${outcome.matches.take(3).map { it.label }}"
            SearchOutcome.NoMatch -> "no match"
        }

    @Test fun `a clear reference opens directly`() {
        val expected = mapOf(
            "ps 23" to "Psalm 23", "ps 2" to "Psalm 2", "john 3" to "John 3", "jn 3:16" to "John 3",
            "1 jn 3" to "1 John 3", "1co13" to "1 Corinthians 13", "gen 1" to "Genesis 1",
            "ex 20" to "Exodus 20", "dt 6" to "Deuteronomy 6", "mt 5" to "Matthew 5",
            "mk 4" to "Mark 4", "lk 2" to "Luke 2", "rom 8" to "Romans 8", "eph 2" to "Ephesians 2",
            "phil 4" to "Philippians 4", "heb 11" to "Hebrews 11", "rev 21" to "Revelation 21",
            "jude" to "Jude 1", "gen3" to "Genesis 3", "1co1" to "1 Corinthians 1", "ps1" to "Psalm 1",
            "1 jo 3" to "1 John 3", "2tim 1" to "2 Timothy 1", "song 2" to "Song of Solomon 2",
        )
        assertEquals(expected, expected.mapValues { found(it.key) })
    }

    @Test fun `a tie asks which one`() {
        for (query in listOf("john", "gen", "jo 3", "cor 13")) {
            assertEquals(SearchOutcome.Several(searchChapters(query, chapters)), resolveSearch(query, chapters), query)
        }
    }

    @Test fun `a chapter that doesn't exist is no match`() {
        assertEquals("no match", found("john 99"))
        assertEquals("no match", found(" "))
    }
}
