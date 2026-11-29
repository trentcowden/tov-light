package com.trentcowden.tov

import com.trentcowden.tov.data.Verse

/**
 * One display paragraph. [leadingVerse] is the number of the verse that opens it, if
 * any; the screen draws it in the left gutter. Verses that begin mid-paragraph get no
 * number, so [text] is plain prose.
 *
 * [leadingQuote] holds any opening quote marks split off the front of [text], so the
 * screen can hang them to the left of the text edge.
 */
data class Paragraph(val leadingVerse: Int?, val text: String, val leadingQuote: String? = null)

private const val OPENING_QUOTES = "“‘"

/**
 * Turns a chapter's verses into display paragraphs.
 *
 * Each verse's text already carries a trailing space, and "\n\n" marks a paragraph
 * break, which can fall mid-verse (e.g. Genesis 1:5). So we join the chapter into one
 * string, remembering where each verse starts, then split it at the breaks.
 */
fun chapterToParagraphs(verses: List<Verse>): List<Paragraph> {
    val verseStarts = mutableMapOf<Int, Int>()
    val chapter = buildString {
        verses.forEach { verse ->
            verseStarts[length] = verse.verse
            append(verse.text)
        }
    }

    val paragraphs = mutableListOf<Paragraph>()
    var start = 0
    while (start < chapter.length) {
        val end = chapter.indexOf("\n\n", start).let { if (it == -1) chapter.length else it }
        val body = chapter.substring(start, end).trim()
        if (body.isNotEmpty()) {
            // The paragraph opens a verse if a verse starts before its first character.
            val first = (start until end).first { !chapter[it].isWhitespace() }
            val leading = (start..first).lastOrNull { it in verseStarts }?.let { verseStarts[it] }
            val quote = body.takeWhile { it in OPENING_QUOTES }
            paragraphs += Paragraph(
                leadingVerse = leading,
                text = body.substring(quote.length),
                leadingQuote = quote.ifEmpty { null },
            )
        }
        start = end + 2
    }
    return paragraphs
}
