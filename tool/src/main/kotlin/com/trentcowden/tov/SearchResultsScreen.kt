package com.trentcowden.tov

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.SimpleLightScreen
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightLazyScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

/**
 * Every chapter matching the search, best first, for when no single one stands out. No
 * ViewModel: the search screen hands in the matches, and the only job is to return the tapped chapter via goBack(ref).
 */
class SearchResultsScreen(
    sealedActivity: SealedLightActivity,
    private val query: String,
    private val matches: List<ChapterEntry>,
) : SimpleLightScreen<BibleRef>(sealedActivity) {

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()

        LightTheme(colors = themeColors) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LightThemeTokens.colors.background)
            ) {
                LightTopBar(
                    leftButton = LightBarButton.LightIcon(
                        icon = LightIcons.BACK,
                        onClick = { goBack() },
                    ),
                    center = LightTopBarCenter.Text("“${query.trim()}”"),
                )

                // Lazy, since a short query can match hundreds of chapters.
                LightLazyScrollView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 1f.gridUnitsAsDp(), bottom = 1f.gridUnitsAsDp()),
                    uniformItemHeightGridUnits = ROW_HEIGHT_UNITS,
                ) {
                    items(matches, key = { it.label }) { match ->
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(ROW_HEIGHT_UNITS.gridUnitsAsDp())
                                .lightClickable { goBack(match.ref) },
                        ) {
                            LightText(text = match.label, variant = LightTextVariant.Copy)
                        }
                    }
                }
            }
        }
    }
}

// Every row must be exactly this tall for the lazy list's scroll bar math.
private const val ROW_HEIGHT_UNITS = 3.5f
