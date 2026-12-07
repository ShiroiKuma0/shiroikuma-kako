/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import mozilla.components.browser.state.state.selectedOrDefaultSearchEngine
import mozilla.components.feature.search.ext.buildSearchUrl
import org.mozilla.fenix.R
import org.mozilla.fenix.compose.home.HomeSectionHeader
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.home.ui.horizontalMargin
import org.mozilla.fenix.theme.FirefoxTheme
import org.mozilla.fenix.wallpapers.WallpaperTheme
import mozilla.components.ui.icons.R as iconsR

private const val ROW_HEIGHT_DP = 48
private const val SHOWN_SEARCHES = 5

/**
 * The latest searches, shown on the home page while its address bar is edited (白い熊, 2026-12-07) — what upstream's
 * suggestion list offered before any text was typed. With text typed, those that hold its words.
 *
 * A row runs the search again with the default search engine, in the kind of tab chosen at the top of the page.
 *
 * @param onOpen Invoked with the address of the search the tapped row stands for.
 */
@Composable
internal fun KakoHomeSearches(onOpen: (title: String?, url: String) -> Unit) {
    val context = LocalContext.current
    val query = KakoHomeSearch.query
    val terms by produceState(emptyList<String>(), query) { value = latestSearches(context, query) }
    if (terms.isEmpty()) return

    Spacer(modifier = Modifier.height(24.dp))

    HomeSectionHeader(
        headerText = stringResource(R.string.recent_searches_header),
        modifier = Modifier.padding(horizontal = horizontalMargin),
    )

    Spacer(modifier = Modifier.height(8.dp))

    Column(modifier = Modifier.fillMaxWidth()) {
        terms.forEach { term ->
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(ROW_HEIGHT_DP.dp)
                        .clickable {
                            val engine = context.components.core.store.state.search.selectedOrDefaultSearchEngine
                            engine?.let { onOpen(term, it.buildSearchUrl(term)) }
                        }
                        .padding(horizontal = horizontalMargin),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(iconsR.drawable.mozac_ic_history_24),
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = WallpaperTheme.onWallpaper,
                )

                Spacer(modifier = Modifier.width(12.dp))

                Text(
                    text = term,
                    color = WallpaperTheme.onWallpaper,
                    overflow = TextOverflow.Ellipsis,
                    maxLines = 1,
                    style = FirefoxTheme.typography.body1,
                )
            }
        }
    }
}

/** The search terms the history remembers, newest first, each once — as upstream's own provider reads them. */
private suspend fun latestSearches(context: Context, query: String): List<String> =
    context.components.core.historyStorage
        .getHistoryMetadataSince(Long.MIN_VALUE)
        .asSequence()
        .filter { it.totalViewTime > 0 }
        .sortedByDescending { it.createdAt }
        .mapNotNull { it.key.searchTerm?.takeIf { term -> term.isNotBlank() } }
        .distinct()
        .filter { query.isBlank() || KakoHomeSearch.matches(query, it, null) }
        .take(SHOWN_SEARCHES)
        .toList()
