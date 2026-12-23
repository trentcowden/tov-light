package com.trentcowden.tov.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * One of the 66 books. Maps 1:1 to the `books` table built by scripts/build_bible_db.py.
 * Kept apart from [Verse] so its name isn't repeated on all 31,000 verses.
 */
@Entity(tableName = "books")
data class Book(
    @PrimaryKey val book: Int,  // canonical book number, 1..66
    val name: String,           // e.g. "John"
    val chapters: Int,          // how many chapters it has
)
