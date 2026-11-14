package com.trentcowden.tov

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import com.trentcowden.tov.data.Verse
import kotlin.test.Test
import kotlin.test.assertEquals

class ChapterTextTest {

    private val numberStyle = SpanStyle(color = Color.Gray)

    private fun verse(number: Int, text: String) = Verse(
        id = number, book = 1, bookId = "GEN", bookName = "Genesis",
        chapter = 1, verse = number, text = text,
    )

    private fun paragraphs(vararg verses: Verse) =
        chapterToParagraphs(verses.toList(), numberStyle)

    /** (leading verse, text) pairs, for compact assertions. */
    private fun List<Paragraph>.simple() = map { it.leadingVerse to it.text.text }

    @Test fun `verses flow together until a paragraph break`() {
        val result = paragraphs(
            verse(1, "In the beginning. "),
            verse(2, "Now the earth.\n\n"),
            verse(3, "And God said. "),
        )
        assertEquals(
            listOf(1 to "In the beginning. 2 Now the earth.", 3 to "And God said."),
            result.simple(),
        )
    }

    @Test fun `a break in the middle of a verse starts a paragraph with no leading number`() {
        // Shaped like Genesis 1:5 in the BSB.
        val result = paragraphs(
            verse(5, "God called the light “day.”\n\nAnd there was evening.\n\n"),
            verse(6, "And God said. "),
        )
        assertEquals(
            listOf(
                5 to "God called the light “day.”",
                null to "And there was evening.",
                6 to "And God said.",
            ),
            result.simple(),
        )
    }

    @Test fun `only inline verse numbers get the number style`() {
        val paragraph = paragraphs(verse(9, "Ten words. "), verse(10, "More.\n\n")).single()
        assertEquals(9, paragraph.leadingVerse)
        val styled = paragraph.text.spanStyles.map { paragraph.text.text.substring(it.start, it.end) }
        assertEquals(listOf("10"), styled)
        paragraph.text.spanStyles.forEach { assertEquals(numberStyle, it.item) }
    }

    @Test fun `number styles stay on the right characters after a split`() {
        val result = paragraphs(verse(1, "A.\n\nB. "), verse(2, "C. "))
        val second = result[1]
        assertEquals(null, second.leadingVerse)
        assertEquals("B. 2 C.", second.text.text)
        assertEquals(listOf("2"), second.text.spanStyles.map { second.text.text.substring(it.start, it.end) })
    }

    @Test fun `three-digit verse numbers are lifted whole`() {
        val paragraph = paragraphs(verse(176, "I have strayed like a lost sheep.\n\n")).single()
        assertEquals(176 to "I have strayed like a lost sheep.", paragraph.leadingVerse to paragraph.text.text)
        assertEquals(emptyList(), paragraph.text.spanStyles)
    }

    @Test fun `no empty paragraphs from trailing breaks`() {
        assertEquals(1, paragraphs(verse(1, "End.\n\n")).size)
        assertEquals(emptyList(), paragraphs())
    }
}
