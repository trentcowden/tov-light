package com.trentcowden.tov

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.viewModelScope
import com.thelightphone.sdk.LightViewModel
import com.thelightphone.sdk.SimpleLightScreen
import com.trentcowden.tov.data.BibleDb
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Holds the whole state of the search page, because the screen's own state is discarded
 * while a book's chapters are showing and this isn't: coming back finds the page as it was.
 */
class SearchViewModel(private val db: BibleDb) : LightViewModel<BibleRef>() {

    val query = TextFieldState()

    /** Whether the keyboard is up. */
    val typing = MutableStateFlow(true)

    val listState = LazyListState()

    /** The query [listState] was last scrolled for, so only a new one goes back to the top. */
    var listedQuery = ""

    private val _search = MutableStateFlow<BibleSearch?>(null)

    /** Null until the books are loaded. */
    val search: StateFlow<BibleSearch?> = _search

    override fun onScreenShow(screen: SimpleLightScreen<BibleRef>) {
        super.onScreenShow(screen)
        if (_search.value == null) viewModelScope.launch {
            _search.value = BibleSearch(db.verseDao().books())
        }
    }
}
