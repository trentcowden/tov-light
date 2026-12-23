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
 * "Go to chapter": Light's text editor. The title says where GO leads as you type:
 * straight to a chapter when one clearly fits, or to the list of matches when several do.
 * The bottom bar also opens the book list, to browse. Returns the chosen chapter.
 *
 * On a phone with Light's keyboard app, the SDK opens that instead of the embedded
 * keyboard. It can't change its labels while you type and only hands the text back at the
 * end, so submitting has to work from the text alone, without the reader having seen
 * where it would lead.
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
        val outcome = remember(queryText, chapters) { resolveSearch(queryText, chapters) }
        val missed = queryText.isNotBlank() && chapters.isNotEmpty()

        LightTheme(colors = themeColors) {
            LightTextInputEditor(
                // The hint goes in the title, not on the button: the number keys hide the
                // bottom bar, just when the chapter is being typed.
                title = when (outcome) {
                    is SearchOutcome.Found -> "Go to ${outcome.chapter.label}"
                    is SearchOutcome.Several -> "Several matches"
                    SearchOutcome.NoMatch -> if (missed) "No matches" else "Go to chapter"
                },
                state = viewModel.query,
                onSubmit = { submit(it.toString()) },
                onBack = { goBack() },
                keyboardOptionsFlow = keyboardOptions,
                submitLabel = "GO",
                singleLine = true,
                autoCapitalize = false,
                leftBottomBarItem = LightBarButton.LightIcon(
                    icon = LightIcons.LIST,
                    contentDescription = "Books",
                    onClick = {
                        navigateTo({ activity -> BookListScreen(activity) }) { ref -> goBack(ref) }
                    },
                ),
            )
        }
    }

    // Looks the text up again rather than using what was last drawn: text from the keyboard
    // app is submitted before the screen has redrawn with it.
    private fun submit(query: String) {
        when (val outcome = resolveSearch(query, viewModel.chapters.value)) {
            is SearchOutcome.Found -> goBack(outcome.chapter.ref)
            is SearchOutcome.Several ->
                navigateTo({ activity -> SearchResultsScreen(activity, query, outcome.matches) }) { ref ->
                    goBack(ref)
                }
            SearchOutcome.NoMatch -> Unit // stay here; the title says so
        }
    }
}
