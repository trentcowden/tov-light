package com.trentcowden.tov.data

import androidx.room.Dao
import androidx.room.Query

@Dao
interface VerseDao {
    /** All 66 books, in canonical order. */
    @Query("SELECT * FROM books ORDER BY book")
    suspend fun books(): List<Book>

    @Query("SELECT * FROM books WHERE book = :book")
    suspend fun book(book: Int): Book

    /** Every verse of one chapter, in order. */
    @Query("SELECT * FROM verses WHERE book = :book AND chapter = :chapter ORDER BY verse")
    suspend fun chapter(book: Int, chapter: Int): List<Verse>

    /** The chapter's title (a Psalm title), or null if it has none. */
    @Query("SELECT text FROM chapter_titles WHERE book = :book AND chapter = :chapter")
    suspend fun chapterTitle(book: Int, chapter: Int): String?
}
