package com.trentcowden.tov

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import com.trentcowden.tov.data.Verse

/**
 * One display paragraph. [leadingVerse] is the verse number that opens it, if any;
 * the screen draws that number in the left gutter so paragraph text always lines up.
 * Verse numbers later in the paragraph stay inline in [text], styled as given.
 */
data class Paragraph(val leadingVerse: Int?, val text: AnnotatedString)

/**
 * Turns a chapter's verses into display paragraphs.
 *
 * Each verse's text already carries a trailing space, and "\n\n" marks a paragraph
 * break, which can fall mid-verse (e.g. Genesis 1:5). So we build the chapter as one
 * styled string, then split it at the breaks so each paragraph keeps its spans.
 */
fun chapterToParagraphs(
    verses: List<Verse>,
    verseNumberStyle: SpanStyle,
): List<Paragraph> {
    // Where each verse number sits in the chapter string, so a paragraph that starts
    // on one can lift it out.
    val numberStarts = mutableMapOf<Int, Verse>()
    val chapter = buildAnnotatedString {
        verses.forEach { verse ->
            numberStarts[length] = verse
            withStyle(verseNumberStyle) { append(verse.verse.toString()) }
            append(" ")
            append(verse.text)
        }
    }

    val paragraphs = mutableListOf<Paragraph>()
    var start = 0
    while (start < chapter.length) {
        val end = chapter.text.indexOf("\n\n", start).let { if (it == -1) chapter.length else it }
        val first = (start until end).firstOrNull { !chapter.text[it].isWhitespace() }
        if (first != null) {
            val leading = numberStarts[first]
            val bodyStart = if (leading != null) first + leading.verse.toString().length else first
            val body = chapter.subSequence(bodyStart, end).trimmed()
            if (body.isNotEmpty()) paragraphs += Paragraph(leading?.verse, body)
        }
        start = end + 2
    }
    return paragraphs
}

private fun AnnotatedString.trimmed(): AnnotatedString {
    val first = text.indexOfFirst { !it.isWhitespace() }
    if (first == -1) return AnnotatedString("")
    return subSequence(first, text.indexOfLast { !it.isWhitespace() } + 1)
}
