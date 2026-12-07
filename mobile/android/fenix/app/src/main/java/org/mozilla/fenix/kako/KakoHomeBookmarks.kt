/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mozilla.components.concept.storage.BookmarkNode
import org.mozilla.fenix.R
import org.mozilla.fenix.compose.Favicon
import org.mozilla.fenix.compose.home.HomeSectionHeader
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.home.topsites.TOP_SITES_ITEM_BOTTOM_SPACING
import org.mozilla.fenix.home.topsites.TOP_SITES_ITEM_TOP_SPACING
import org.mozilla.fenix.home.topsites.TOP_SITES_SPACING
import org.mozilla.fenix.home.topsites.TopSiteColors
import org.mozilla.fenix.home.topsites.TopSiteItemText
import org.mozilla.fenix.home.topsites.calculateTopSitesRowLayout
import org.mozilla.fenix.home.ui.horizontalMargin

private const val BOOKMARKS_SHOWN = 30

/**
 * The home page's bookmarks (白い熊, 2026-12-07): one row under the shortcuts, drawn as the shortcuts are and
 * scrolled sideways — the bookmarks added last, newest first. It stands in for upstream's row of bookmark cards.
 *
 * @param topSiteColors The colours of the shortcuts, which the tiles share.
 * @param onOpen Invoked with the title and the address of the tile that was tapped.
 * @param onShowAll Invoked by the header's button, which leads to the bookmarks screen.
 */
@Composable
internal fun KakoHomeBookmarks(
    topSiteColors: TopSiteColors,
    onOpen: (title: String?, url: String) -> Unit,
    onShowAll: () -> Unit,
) {
    val context = LocalContext.current
    val bookmarks by produceState(emptyList<BookmarkNode>()) {
        value =
            context.components.core.bookmarksStorage
                .getRecentBookmarks(BOOKMARKS_SHOWN)
                .getOrDefault(emptyList())
                .filter { it.url != null }
    }
    if (bookmarks.isEmpty()) return

    Spacer(modifier = Modifier.height(24.dp))

    HomeSectionHeader(
        headerText = stringResource(R.string.home_bookmarks_title),
        modifier = Modifier.padding(horizontal = horizontalMargin),
        description = stringResource(R.string.home_bookmarks_show_all_content_description),
        onButtonClick = onShowAll,
    )

    Spacer(modifier = Modifier.height(8.dp))

    BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = horizontalMargin)) {
        val layout = remember(maxWidth) { calculateTopSitesRowLayout(maxWidth) }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(TOP_SITES_SPACING),
            verticalAlignment = Alignment.Top,
        ) {
            bookmarks.forEach { bookmark ->
                val url = bookmark.url.orEmpty()
                key(bookmark.guid) {
                    Column(
                        modifier =
                            Modifier.width(layout.itemWidth)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    onOpen(bookmark.title, url)
                                },
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Spacer(modifier = Modifier.height(TOP_SITES_ITEM_TOP_SPACING))

                        Card(
                            modifier = Modifier.size(layout.faviconCardSize),
                            shape = CircleShape,
                            colors =
                                CardDefaults.cardColors(containerColor = topSiteColors.faviconCardBackgroundColor),
                            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Favicon(url = url, size = layout.faviconSize)
                            }
                        }

                        Spacer(modifier = Modifier.height(TOP_SITES_ITEM_BOTTOM_SPACING))

                        TopSiteItemText(
                            title = bookmark.title?.takeIf { it.isNotBlank() } ?: url,
                            maxTitleLines = 2,
                            isSponsored = false,
                            topSiteColors = topSiteColors,
                            itemWidth = layout.itemWidth,
                        )
                    }
                }
            }
        }
    }
}
