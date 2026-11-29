package com.trentcowden.tov

import com.trentcowden.tov.data.Verse
import kotlin.test.Test
import kotlin.test.assertEquals

class ChapterTextTest {

    private fun verse(number: Int, text: String) = Verse(
        id = number, book = 1, bookId = "GEN", bookName = "Genesis",
        chapter = 1, verse = number, text = text,
    )

    /** (leading verse, text) pairs, for compact assertions. */
    private fun paragraphs(vararg verses: Verse) =
        chapterToParagraphs(verses.toList()).map { it.leadingVerse to it.text }

    @Test fun `verses flow together without numbers until a paragraph break`() {
        assertEquals(
            listOf(1 to "In the beginning. Now the earth.", 3 to "And God said."),
            paragraphs(
                verse(1, "In the beginning. "),
                verse(2, "Now the earth.\n\n"),
                verse(3, "And God said. "),
            ),
        )
    }

    @Test fun `a break in the middle of a verse starts a paragraph with no leading number`() {
        // Shaped like Genesis 1:5 in the BSB.
        assertEquals(
            listOf(
                5 to "God called the light “day.”",
                null to "And there was evening.",
                6 to "And God said.",
            ),
            paragraphs(
                verse(5, "God called the light “day.”\n\nAnd there was evening.\n\n"),
                verse(6, "And God said. "),
            ),
        )
    }

    @Test fun `three-digit verse numbers lead their paragraph`() =
        assertEquals(
            listOf(176 to "I have strayed like a lost sheep."),
            paragraphs(verse(176, "I have strayed like a lost sheep.\n\n")),
        )

    @Test fun `leading whitespace in a verse still counts as its start`() =
        assertEquals(listOf(2 to "B."), paragraphs(verse(1, "\n\n"), verse(2, " B. ")))

    @Test fun `no empty paragraphs from trailing breaks`() {
        assertEquals(1, paragraphs(verse(1, "End.\n\n")).size)
        assertEquals(emptyList(), paragraphs())
    }

    @Test fun `opening quotes are split off to hang`() {
        val result = chapterToParagraphs(
            listOf(
                verse(1, "Then he said:\n\n"),
                verse(2, "“Come now, let us reason. ‘Who’ asked?\n\n"),
                verse(3, "‘And he said.’ "),
            ),
        )
        assertEquals(
            listOf(
                Paragraph(1, "Then he said:", null),
                Paragraph(2, "Come now, let us reason. ‘Who’ asked?", "“"),
                Paragraph(3, "And he said.’", "‘"),
            ),
            result,
        )
    }
}
