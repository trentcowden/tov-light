package com.trentcowden.tov

/** One chapter as a search candidate, e.g. label "Psalm 23". */
data class ChapterEntry(val ref: BibleRef, val label: String)

/**
 * Fuzzy chapter search, modeled on the iOS app (which uses microfuzz over the same
 * "Book N" labels). Matches are ranked in tiers, best first:
 *
 *  0. the label equals the query            "john 3"  -> John 3
 *  1. the label starts with the query       "john"    -> John 1, John 2, ...
 *  2. each query word starts a label word,  "ps 23"   -> Psalm 23
 *     in order                              "1 jo 3"  -> 1 John 3
 *  3. the label contains the query          "lm 23"   -> Psalm 23
 *  4. the query's letters appear in order   "1co13"   -> 1 Corinthians 13
 *
 * Within a tier: more query words matching a label word exactly (so "ps 2" puts
 * Psalm 2 before Psalm 20), then fewer jumps for tier 4, then Bible order, which
 * keeps each book's chapters together ("jo" -> Joshua, Job, Joel, Jonah, John).
 * Anything after a ":" is ignored, so "jn 3:16" searches "jn 3".
 */
fun searchChapters(query: String, chapters: List<ChapterEntry>): List<ChapterEntry> {
    val q = normalize(query.substringBefore(':'))
    if (q.isEmpty()) return emptyList()
    val qWords = q.split(' ')
    val qLetters = q.replace(" ", "")

    return chapters.withIndex()
        .mapNotNull { (index, entry) ->
            score(q, qWords, qLetters, normalize(entry.label))?.let { Ranked(it, index, entry) }
        }
        .sortedWith(compareBy({ it.score.tier }, { -it.score.exactWords }, { it.score.runs }, { it.index }))
        .map { it.entry }
}

private data class Score(val tier: Int, val exactWords: Int = 0, val runs: Int = 0)

private data class Ranked(val score: Score, val index: Int, val entry: ChapterEntry)

/** Lowercase, symbols to spaces, whitespace collapsed. */
private fun normalize(s: String): String =
    s.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

private fun score(q: String, qWords: List<String>, qLetters: String, label: String): Score? {
    if (label == q) return Score(tier = 0)
    if (label.startsWith(q)) return Score(tier = 1)
    wordPrefixMatch(qWords, label.split(' '))?.let { return Score(tier = 2, exactWords = it) }
    if (q in label) return Score(tier = 3)
    subsequenceRuns(qLetters, label.replace(" ", ""))?.let { return Score(tier = 4, runs = it) }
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
 * the match takes (fewer = tighter). Otherwise null.
 */
private fun subsequenceRuns(needle: String, hay: String): Int? {
    var runs = 0
    var h = 0
    var lastMatch = -2
    for (c in needle) {
        while (h < hay.length && hay[h] != c) h++
        if (h == hay.length) return null
        if (h != lastMatch + 1) runs++
        lastMatch = h
        h++
    }
    return runs
}
