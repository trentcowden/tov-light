package com.trentcowden.tov

import com.trentcowden.tov.data.Book
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BibleSearchTest {

    // The whole Bible, since what comes first depends on every other book.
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
    private val search = BibleSearch(
        books.mapIndexed { i, (name, chapters) -> Book(book = i + 1, name = name, chapters = chapters) }
    )

    private fun results(query: String) = search.search(query).map { it.label }
    private fun top(query: String) = results(query).firstOrNull()

    @Test fun `nothing typed lists every book in order`() {
        assertEquals(books.map { it.first }, results(""))
        assertEquals(books.map { it.first }, results("  "))
    }

    @Test fun `a name lists books, in Bible order`() {
        assertEquals(listOf("Joshua", "Job", "Joel", "Jonah", "John", "1 John", "2 John", "3 John"), results("jo"))
        assertEquals(listOf("John", "1 John", "2 John", "3 John"), results("john"))
        assertEquals(listOf("Genesis"), results("gen"))
    }

    @Test fun `a leading number is part of the book's name`() {
        assertEquals(listOf("3 John"), results("3"))
        assertEquals(listOf("1 Corinthians"), results("1co"))
        assertEquals("1 John", top("1 jn"))
    }

    @Test fun `a number after the name lists chapters`() {
        assertEquals(listOf("Psalm 23"), results("ps 23"))
        assertEquals(
            listOf("Joshua 3", "Job 3", "Joel 3", "Jonah 3", "John 3", "1 John 3"),
            results("jo 3").take(6),
        )
    }

    @Test fun `exact chapter number beats longer numbers`() =
        assertEquals(listOf("Psalm 2", "Psalm 20", "Psalm 21"), results("ps 2").take(3))

    @Test fun `common references come first`() {
        val expected = mapOf(
            "John 3" to "John 3", "JOHN 3:16" to "John 3", "jn 3:16" to "John 3", "ps 2" to "Psalm 2",
            "1 jn 3" to "1 John 3", "1co13" to "1 Corinthians 13", "2 cor 5" to "2 Corinthians 5",
            "gen 1" to "Genesis 1", "ex 20" to "Exodus 20", "dt 6" to "Deuteronomy 6",
            "mt 5" to "Matthew 5", "mk 4" to "Mark 4", "lk 2" to "Luke 2", "rom 8" to "Romans 8",
            "eph 2" to "Ephesians 2", "phil 4" to "Philippians 4", "phlp 4" to "Philippians 4",
            "heb 11" to "Hebrews 11", "rev 21" to "Revelation 21", "jude 1" to "Jude 1",
            "gen3" to "Genesis 3", "1co1" to "1 Corinthians 1", "ps1" to "Psalm 1",
            "1 jo 3" to "1 John 3", "2tim 1" to "2 Timothy 1", "song 2" to "Song of Solomon 2",
        )
        assertEquals(expected, expected.mapValues { top(it.key) })
    }

    @Test fun `common abbreviations find their book`() {
        val expected = mapOf(
            "lv" to "Leviticus", "dt" to "Deuteronomy", "mt" to "Matthew",
            "mk" to "Mark", "lk" to "Luke", "jn" to "John", "rm" to "Romans", "jas" to "James",
            "1 pt" to "1 Peter", "2 tm" to "2 Timothy", "rv" to "Revelation",
        )
        assertEquals(expected, expected.mapValues { top(it.key) })
        // Could be either, so both need to be in sight.
        assertEquals(listOf("Nahum", "Numbers"), results("nm").take(2))
    }

    @Test fun `every book is first for its own name`() {
        for ((name, _) in books) assertEquals(name, top(name))
    }

    @Test fun `what doesn't exist finds nothing`() {
        assertTrue(results("zzz").isEmpty())
        assertTrue(results("john 99").isEmpty())
    }
}
