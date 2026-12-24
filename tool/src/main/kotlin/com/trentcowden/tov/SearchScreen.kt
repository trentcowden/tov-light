package com.trentcowden.tov

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightLazyScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable
import com.trentcowden.tov.data.BibleDbHolder

/**
 * Pick where to read: a search field over the list of books, which narrows as you type.
 * Scrolling the list puts the keyboard away, and tapping the field brings it back.
 * Returns the chosen chapter.
 */
class SearchScreen(private val sealedActivity: SealedLightActivity) :
    LightScreen<BibleRef, SearchViewModel>(sealedActivity) {

    override val viewModelClass: Class<SearchViewModel>
        get() = SearchViewModel::class.java

    override fun createViewModel() = SearchViewModel(BibleDbHolder.get(lightContext))

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val search by viewModel.search.collectAsState()
        val typing by viewModel.typing.collectAsState()
        val listState = viewModel.listState

        val query = viewModel.query.text.toString()
        val results = remember(query, search) { search?.search(query) }

        LaunchedEffect(query) {
            if (query != viewModel.listedQuery) {
                viewModel.listedQuery = query
                listState.scrollToItem(0)
            }
        }
        LaunchedEffect(listState) {
            listState.interactionSource.interactions.collect {
                if (it is DragInteraction.Start) viewModel.typing.value = false
            }
        }

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background)
            ) {
                Box {
                    LightTopBar(
                        leftButton = LightBarButton.LightIcon(
                            icon = LightIcons.BACK,
                            onClick = { goBack() },
                        ),
                    )
                    SearchField(
                        state = viewModel.query,
                        showCursor = typing,
                        onTap = { viewModel.typing.value = true },
                        modifier = Modifier
                            .matchParentSize()
                            .padding(start = FIELD_START_UNITS.gridUnitsAsDp(), end = 1f.gridUnitsAsDp()),
                    )
                }

                LightLazyScrollView(
                    listState = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 1f.gridUnitsAsDp()),
                    uniformItemHeightGridUnits = ROW_HEIGHT_UNITS,
                ) {
                    if (results?.isEmpty() == true) {
                        item { ResultRow("No matches", lighten = true) }
                    }
                    items(results.orEmpty(), key = { it.label }) { result ->
                        ResultRow(result.label, Modifier.lightClickable { open(result) })
                    }
                }

                if (typing) SearchKeyboard(viewModel.query, sealedActivity.vibrator, onReturn = ::openFirst)
            }
        }
    }

    /** The return key opens the top row, or just closes the keyboard if nothing is typed. */
    private fun openFirst() {
        val query = viewModel.query.text.toString()
        if (query.isBlank()) {
            viewModel.typing.value = false
        } else {
            viewModel.search.value?.search(query)?.firstOrNull()?.let(::open)
        }
    }

    private fun open(result: SearchResult) {
        val book = result.book
        // A book with one chapter has nothing to choose between.
        val chapter = result.chapter ?: 1.takeIf { book.chapters == 1 }
        if (chapter != null) {
            goBack(BibleRef(book.book, chapter))
        } else {
            navigateTo({ activity -> ChapterListScreen(activity, book.name, book.chapters) }) {
                goBack(BibleRef(book.book, it))
            }
        }
    }
}

@Composable
private fun ResultRow(text: String, modifier: Modifier = Modifier, lighten: Boolean = false) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .fillMaxWidth()
            .height(ROW_HEIGHT_UNITS.gridUnitsAsDp()),
    ) {
        LightText(text = text, variant = LightTextVariant.Fine, lighten = lighten)
    }
}

// Every row must be exactly this tall for the lazy list's scroll bar math.
private const val ROW_HEIGHT_UNITS = 3f

// Clears the back arrow.
private const val FIELD_START_UNITS = 4f
