package com.trentcowden.tov

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import com.thelightphone.sdk.InitialScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.designVerticalPxToSp
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.trentcowden.tov.data.BibleDbHolder
import com.trentcowden.tov.data.ReadingPositionStore
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

@InitialScreen
class BibleScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, BibleViewModel>(sealedActivity) {

    override val viewModelClass: Class<BibleViewModel>
        get() = BibleViewModel::class.java

    override fun createViewModel() = BibleViewModel(
        db = BibleDbHolder.get(lightContext),
        positionStore = ReadingPositionStore(lightContext.dataStore),
    )

    @Composable
    override fun Content() {
        val state by viewModel.state.collectAsState()
        val themeColors by LightThemeController.colors.collectAsState()

        val scrollState = rememberScrollState()
        RestoreAndTrackScroll(state.ref, scrollState, viewModel)

        LightTheme(colors = themeColors) {
            val colors = LightThemeTokens.colors
            // The gutter number sits in a box one paragraph line tall, centered, so it
            // lines up with the middle of the paragraph's first line.
            val firstLineHeight = with(LocalDensity.current) {
                LightThemeTokens.typography.paragraph.lineHeight.value.designVerticalPxToSp().toDp()
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
            ) {
                LightScrollView(
                    scrollState = scrollState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        // Pad only the start: LightScrollView already reserves a gutter
                        // on the end for its scroll bar, which should sit at the edge.
                        .padding(start = PAGE_MARGIN_UNITS.gridUnitsAsDp())
                ) {
                    // Inside the scroll view, so it scrolls away and text still reaches the top edge.
                    Spacer(modifier = Modifier.height(TOP_SPACE_UNITS.gridUnitsAsDp()))

                    // A Psalm title, in the quieter secondary color like the verse numbers.
                    state.title?.let { title ->
                        LightText(
                            text = title,
                            variant = LightTextVariant.Paragraph,
                            lighten = true,
                            // Line up with the paragraph text, past the verse-number gutter.
                            modifier = Modifier.padding(start = GUTTER_UNITS.gridUnitsAsDp()),
                        )
                        Spacer(modifier = Modifier.height(PARAGRAPH_GAP_UNITS.gridUnitsAsDp()))
                    }

                    val paragraphs = chapterToParagraphs(state.verses)
                    paragraphs.forEachIndexed { index, paragraph ->
                        HangingParagraph(
                            gutter = {
                                // A verse number that opens a paragraph hangs in the
                                // gutter, so every paragraph's text starts at the same edge.
                                Box(
                                    contentAlignment = Alignment.CenterEnd,
                                    modifier = Modifier
                                        .width(GUTTER_UNITS.gridUnitsAsDp())
                                        .height(firstLineHeight)
                                        .padding(end = GUTTER_GAP_UNITS.gridUnitsAsDp()),
                                ) {
                                    paragraph.leadingVerse?.let {
                                        LightText(
                                            text = it.toString(),
                                            variant = LightTextVariant.Superfine,
                                            lighten = true,
                                            maxLines = 1,
                                            modifier = Modifier.wrapContentWidth(
                                                align = Alignment.End,
                                                unbounded = true,
                                            ),
                                        )
                                    }
                                }
                            },
                            quote = paragraph.leadingQuote?.let { quote ->
                                {
                                    LightText(
                                        text = quote,
                                        variant = LightTextVariant.Paragraph,
                                        maxLines = 1,
                                    )
                                }
                            },
                            text = {
                                LightText(
                                    text = paragraph.text,
                                    variant = LightTextVariant.Paragraph,
                                )
                            },
                        )
                        if (index < paragraphs.lastIndex) {
                            Spacer(modifier = Modifier.height(PARAGRAPH_GAP_UNITS.gridUnitsAsDp()))
                        }
                    }
                }

                // Chapter navigation: previous / title / next. Arrows hide at the two
                // ends of the Bible; tapping the title opens the table of contents.
                LightBottomBar(
                    items = listOf(
                        if (state.hasPrevious) {
                            LightBarButton.LightIcon(
                                icon = LightIcons.BACK,
                                onClick = { viewModel.previous() },
                            )
                        } else null,
                        LightBarButton.Text(
                            text = state.reference.ifEmpty { "Loading…" },
                            onClick = {
                                navigateTo({ activity -> SearchScreen(activity) }) { ref ->
                                    viewModel.goTo(ref.book, ref.chapter)
                                }
                            },
                        ),
                        if (state.hasNext) {
                            LightBarButton.LightIcon(
                                icon = LightIcons.ARROW_RIGHT,
                                onClick = { viewModel.next() },
                            )
                        } else null,
                    ),
                )
            }
        }
    }
}

/**
 * Lays out one paragraph: [gutter] on the left, then [text] filling the rest. An
 * opening [quote] hangs just left of the text edge, in the gap after the gutter, so
 * the letters line up with unquoted paragraphs and the verse numbers stay put.
 * The quote and text are both placed at the top, so their first lines share a baseline.
 */
@Composable
private fun HangingParagraph(
    gutter: @Composable () -> Unit,
    quote: (@Composable () -> Unit)?,
    text: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(gutter, quote ?: {}, text),
        modifier = Modifier.fillMaxWidth(),
    ) { (gutterMeasurables, quoteMeasurables, textMeasurables), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val gutterPlaceable = gutterMeasurables.single().measure(loose)
        val quotePlaceable = quoteMeasurables.singleOrNull()?.measure(loose)
        val textX = gutterPlaceable.width
        val textPlaceable = textMeasurables.single()
            .measure(loose.copy(maxWidth = (constraints.maxWidth - textX).coerceAtLeast(0)))
        val quoteWidth = quotePlaceable?.width ?: 0
        val height = maxOf(gutterPlaceable.height, textPlaceable.height)

        layout(constraints.maxWidth, height) {
            gutterPlaceable.placeRelative(0, 0)
            quotePlaceable?.placeRelative(textX - quoteWidth, 0)
            textPlaceable.placeRelative(textX, 0)
        }
    }
}

/**
 * Whenever a chapter is shown, scroll to where the reader left off in it (the top, for
 * a newly opened chapter), then keep reporting the position so it can be saved.
 * Keyed on [ref], so moving to another chapter cancels the old tracking and restarts.
 */
@OptIn(FlowPreview::class)
@Composable
private fun RestoreAndTrackScroll(
    ref: BibleRef?,
    scrollState: ScrollState,
    viewModel: BibleViewModel,
) {
    LaunchedEffect(ref) {
        if (ref == null) return@LaunchedEffect
        val target = viewModel.scrollPx
        if (target > 0) {
            // scrollTo clamps to the current content height, so wait for the chapter
            // to be laid out first. Give up after a moment if it never gets that tall
            // (e.g. the layout changed), and settle for as far as it goes.
            withTimeoutOrNull(RESTORE_TIMEOUT_MS) {
                snapshotFlow { scrollState.maxValue }.first { it >= target }
            }
        }
        scrollState.scrollTo(target)
        snapshotFlow { scrollState.value }
            .debounce(SCROLL_SAVE_DEBOUNCE_MS)
            .collect { viewModel.onScrolled(ref, it) }
    }
}

private const val RESTORE_TIMEOUT_MS = 1_000L
private const val SCROLL_SAVE_DEBOUNCE_MS = 400L

private const val TOP_SPACE_UNITS = 1f
private const val PARAGRAPH_GAP_UNITS = 0.75f

// Left edge: a small page margin, then a gutter for verse numbers that open a
// paragraph. The gap after the number is wide enough for a hanging opening quote
// plus breathing room, so numbers sit at the same place whether or not one follows.
// Three-digit numbers (Psalm 119:176) may reach into the page margin.
private const val PAGE_MARGIN_UNITS = 0.25f
private const val GUTTER_UNITS = 2.25f
private const val GUTTER_GAP_UNITS = 1f
