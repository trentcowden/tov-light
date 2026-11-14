package com.trentcowden.tov

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.rememberKeyboardOptions
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightTextInputEditor
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.trentcowden.tov.data.BibleDbHolder

/**
 * "Go to chapter": Light's text editor, with the keyboard up. As you type, the title
 * shows the best-matching chapter, and GO jumps there. The bottom bar also opens the
 * book list (to browse) and the full list of matches. Returns the chosen chapter.
 */
class SearchScreen(sealedActivity: SealedLightActivity) :
    LightScreen<BibleRef, SearchViewModel>(sealedActivity) {

    override val viewModelClass: Class<SearchViewModel>
        get() = SearchViewModel::class.java

    override fun createViewModel() = SearchViewModel(BibleDbHolder.get(lightContext))

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val chapters by viewModel.chapters.collectAsState()
        val keyboardOptions = rememberKeyboardOptions()

        val queryText = viewModel.query.text.toString()
        val matches = remember(queryText, chapters) { searchChapters(queryText, chapters) }
        val best = matches.firstOrNull()

        LightTheme(colors = themeColors) {
            LightTextInputEditor(
                title = when {
                    queryText.isBlank() -> "Go to chapter"
                    best == null -> "No matches"
                    else -> best.label
                },
                state = viewModel.query,
                onSubmit = { best?.let { goBack(it.ref) } },
                onBack = { goBack() },
                keyboardOptionsFlow = keyboardOptions,
                submitLabel = "GO",
                singleLine = true,
                leftBottomBarItem = LightBarButton.LightIcon(
                    icon = LightIcons.LIST,
                    contentDescription = "Books",
                    onClick = {
                        navigateTo({ activity -> BookListScreen(activity) }) { ref -> goBack(ref) }
                    },
                ),
                rightBottomBarItem = LightBarButton.LightIcon(
                    icon = LightIcons.ELLIPSES,
                    contentDescription = "All matches",
                    enabled = matches.isNotEmpty(),
                    onClick = {
                        navigateTo({ activity -> SearchResultsScreen(activity, queryText, matches) }) { ref ->
                            goBack(ref)
                        }
                    },
                ),
            )
        }
    }
}
