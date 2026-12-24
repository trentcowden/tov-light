package com.trentcowden.tov

import com.trentcowden.tov.data.Book

/** A row in the search list: a whole book, or one of its chapters. */
data class SearchResult(val book: Book, val chapter: Int? = null) {
    val label: String = if (chapter == null) book.name else "${book.name} $chapter"
}

/**
 * Fuzzy search over the Bible's books and chapters.
 *
 * Until a chapter number is typed the results are books, so "jo" is a short list of
 * Joshua, Job, Joel, Jonah and John, not all 24 chapters of Joshua first. A number after
 * the name switches to chapters: "jo 3" is Joshua 3, Job 3 and so on. A leading number
 * belongs to the book's name ("1 co"). Nothing typed lists every book.
 *
 * Matches are ranked in tiers, best first:
 *
 *  0. the label equals the query            "john 3"  -> John 3
 *  1. the label starts with the query       "john"    -> John
 *  2. each query word starts a label word,  "ps 23"   -> Psalm 23
 *     in order                              "1co13"   -> 1 Corinthians 13
 *  3. the label contains the query          "lm 23"   -> Psalm 23
 *  4. the query's letters appear in order   "mt 5"    -> Matthew 5
 *
 * Tiers 3 and 4 are guesses, so they're left out when anything matched better.
 *
 * Within a tier: more query words matching a label word exactly (so "ps 2" puts
 * Psalm 2 before Psalm 20, and "mt 5" puts Matthew 5 before Matthew 15), then fewer
 * jumps and then a shorter name for tier 4 (so "jn" is John before Jonah), then Bible order.
 * Anything after a ":" is ignored, so "jn 3:16" searches "jn 3".
 */
class BibleSearch(books: List<Book>) {

    private class Candidate(val result: SearchResult) {
        val label = normalize(result.label)
    }

    private val allBooks = books.map { SearchResult(it) }
    private val bookCandidates = allBooks.map { Candidate(it) }
    private val chapterCandidates = books.flatMap { book ->
        (1..book.chapters).map { Candidate(SearchResult(book, it)) }
    }

    /** Best first. */
    fun search(query: String): List<SearchResult> {
        val q = normalize(query.substringBefore(':'))
        if (q.isEmpty()) return allBooks
        val qWords = q.split(' ')
        val qLetters = q.replace(" ", "")
        val hasChapter = qWords.size > 1 && qWords.last().first().isDigit()

        // The sort is stable, so equal scores stay in Bible order.
        val ranked = (if (hasChapter) chapterCandidates else bookCandidates)
            .mapNotNull { candidate ->
                score(q, qWords, qLetters, candidate.label)?.let { it to candidate.result }
            }
            .sortedWith(compareBy({ it.first.tier }, { -it.first.exactWords }, { it.first.runs }, { it.first.length }))
        val sure = ranked.takeWhile { it.first.tier <= LAST_SURE_TIER }
        return sure.ifEmpty { ranked }.map { it.second }
    }
}

private const val LAST_SURE_TIER = 2

private data class Score(val tier: Int, val exactWords: Int = 0, val runs: Int = 0, val length: Int = 0)

private val SYMBOLS = Regex("[^a-z0-9]+")
private val LETTER_DIGIT_EDGE = Regex("(?<=[a-z])(?=[0-9])|(?<=[0-9])(?=[a-z])")

/** Lowercase, symbols to spaces, whitespace collapsed, and "1co13" split into "1 co 13". */
private fun normalize(s: String): String =
    s.lowercase().replace(SYMBOLS, " ").replace(LETTER_DIGIT_EDGE, " ").trim()

private fun score(q: String, qWords: List<String>, qLetters: String, label: String): Score? {
    if (label == q) return Score(tier = 0)
    if (label.startsWith(q)) return Score(tier = 1)
    val lWords = label.split(' ')
    wordPrefixMatch(qWords, lWords)?.let { return Score(tier = 2, exactWords = it) }
    val exactWords = qWords.count { it in lWords }
    if (q in label) return Score(tier = 3, exactWords = exactWords)
    subsequenceRuns(qLetters, label.replace(" ", ""))?.let {
        return Score(tier = 4, exactWords = exactWords, runs = it, length = label.length)
    }
    return null
}

/**
 * If each query word is a prefix of a label word, in order, returns how many of those
 * were whole-word matches. Otherwise null.
 */
private fun wordPrefixMatch(qWords: List<String>, lWords: List<String>): Int? {
    var next = 0
    var exact = 0
    for (word in qWords) {
        val found = (next until lWords.size).firstOrNull { lWords[it].startsWith(word) } ?: return null
        if (lWords[found] == word) exact++
        next = found + 1
    }
    return exact
}

/**
 * If [needle]'s characters appear in [hay] in order, returns how many separate runs
 * the match takes (fewer = tighter). Otherwise null. A match at the very start is one
 * run cheaper, so "jn 3" means John 3 rather than 1 John 3.
 */
private fun subsequenceRuns(needle: String, hay: String): Int? {
    var runs = 0
    var h = 0
    var lastMatch = -1
    for (c in needle) {
        while (h < hay.length && hay[h] != c) h++
        if (h == hay.length) return null
        if (h != lastMatch + 1) runs++
        lastMatch = h
        h++
    }
    return runs
}
