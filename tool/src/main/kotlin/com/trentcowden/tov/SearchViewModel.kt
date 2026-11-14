package com.trentcowden.tov

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SimpleLightScreen
import com.trentcowden.tov.data.BibleDb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class SearchViewModel(private val db: BibleDb) : LightViewModel<BibleRef>() {

    /** What's typed. Lives here so it survives a trip to the book list or results. */
    val query = TextFieldState()

    private val _chapters = MutableStateFlow<List<ChapterEntry>>(emptyList())

    /** Every chapter as a search candidate ("Genesis 1" ... "Revelation 22"). */
    val chapters: StateFlow<List<ChapterEntry>> = _chapters

    override fun onScreenShow(screen: SimpleLightScreen<BibleRef>) {
        super.onScreenShow(screen)
        if (_chapters.value.isEmpty()) viewModelScope.launch {
            _chapters.value = db.verseDao().books().flatMap { book ->
                (1..book.chapterCount).map { ChapterEntry(BibleRef(book.book, it), "${book.bookName} $it") }
            }
        }
    }
}
