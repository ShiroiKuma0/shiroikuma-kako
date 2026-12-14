/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import androidx.appcompat.app.AlertDialog
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mozilla.components.concept.storage.BookmarkInfo
import mozilla.components.concept.storage.BookmarkNode
import mozilla.components.concept.storage.BookmarkNodeType
import mozilla.components.concept.storage.BookmarksStorage
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.compose.Favicon
import org.mozilla.fenix.compose.home.HomeSectionHeader
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.home.topsites.TOP_SITES_ITEM_BOTTOM_SPACING
import org.mozilla.fenix.home.topsites.TOP_SITES_ITEM_TOP_SPACING
import org.mozilla.fenix.home.topsites.TOP_SITES_SPACING
import org.mozilla.fenix.home.topsites.TopSiteColors
import org.mozilla.fenix.home.topsites.TopSiteItemText
import org.mozilla.fenix.home.topsites.TopSitesRowLayout
import org.mozilla.fenix.home.topsites.calculateTopSitesRowLayout
import org.mozilla.fenix.home.ui.horizontalMargin

/** The id of the "mobile bookmarks" root, under which the row's directory lives. */
private const val MOBILE_ROOT = "mobile______"
private const val STORE = "kako_home"
private const val KEY_DIRECTORY = "bookmarks_directory"

/** How many bookmarks from elsewhere the "add" choice offers, newest first. */
private const val OFFERED = 300

/**
 * The home page's bookmarks row is one bookmark directory (白い熊, 2026-12-07): "Home page", under the mobile
 * bookmarks. What is in it is the row, in the directory's own order — so the row can also be arranged in the
 * bookmarks screen, or on the desktop through the account.
 */
private object HomeBookmarks {
    /** The directory's id, null when it does not exist yet and [create] is false. */
    suspend fun directory(context: Context, storage: BookmarksStorage, create: Boolean): String? {
        val prefs = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        val title = context.getString(R.string.kako_home_bookmarks_directory)
        val stored = prefs.getString(KEY_DIRECTORY, null)
        if (stored != null && storage.getBookmark(stored).getOrNull()?.type == BookmarkNodeType.FOLDER) return stored
        // A restored or synced profile has the directory under another id: it is known by its name then.
        val found =
            storage.getTree(MOBILE_ROOT).getOrNull()?.children
                ?.firstOrNull { it.type == BookmarkNodeType.FOLDER && it.title == title }
                ?.guid
                ?: if (create) storage.addFolder(MOBILE_ROOT, title).getOrNull() else null
        if (found != null) prefs.edit().putString(KEY_DIRECTORY, found).apply()
        return found
    }

    suspend fun list(context: Context, storage: BookmarksStorage): List<BookmarkNode> {
        val directory = directory(context, storage, create = false) ?: return emptyList()
        return storage.getTree(directory).getOrNull()?.children.orEmpty()
            .filter { it.type == BookmarkNodeType.ITEM && it.url != null }
            .sortedBy { it.position ?: UInt.MAX_VALUE }
    }

    /** Moves [node] to [position] of [parent]; a bookmark keeps its title and address. */
    suspend fun move(storage: BookmarksStorage, node: BookmarkNode, parent: String, position: UInt?) {
        storage.updateNode(node.guid, BookmarkInfo(parent, position, node.title, node.url))
    }
}

/**
 * The home page's bookmarks: one row under the shortcuts, drawn as the shortcuts are and scrolled sideways. It
 * shows the directory "Home page" and stands in for upstream's row of bookmark cards.
 *
 * The last tile adds a bookmark to the row — it is moved into the directory. A long press on a bookmark moves it
 * left or right, takes it off the row (back among the mobile bookmarks, never deleted) or deletes it.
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
    val storage = context.components.core.bookmarksStorage
    val scope = rememberCoroutineScope()
    var changes by remember { mutableIntStateOf(0) }
    val all by produceState(emptyList<BookmarkNode>(), changes) { value = HomeBookmarks.list(context, storage) }
    // While the address bar is edited, the row shows what matches the text.
    val query = KakoHomeSearch.query
    val bookmarks = if (query.isBlank()) all else all.filter { KakoHomeSearch.matches(query, it.title, it.url) }
    val change: (suspend () -> Unit) -> Unit = { work ->
        scope.launch {
            work()
            changes++
        }
    }

    // With a typed text and no match, the row is not there at all — its header and "show all" neither.
    if (query.isNotBlank() && bookmarks.isEmpty()) return

    Spacer(modifier = Modifier.height(8.dp))

    HomeSectionHeader(
        headerText = stringResource(R.string.home_bookmarks_title),
        modifier = Modifier.padding(horizontal = horizontalMargin),
        description = stringResource(R.string.home_bookmarks_show_all_content_description),
        onButtonClick = onShowAll,
    )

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
                    Tile(
                        title = bookmark.title?.takeIf { it.isNotBlank() } ?: url,
                        layout = layout,
                        topSiteColors = topSiteColors,
                        onClick = { onOpen(bookmark.title, url) },
                        // Its place in the whole row, not in what a typed text leaves of it.
                        onLongClick = { arrange(context, storage, bookmark, all.indexOf(bookmark), all.size, change) },
                    ) {
                        Favicon(url = url, size = layout.faviconSize)
                    }
                }
            }

            // The tile that adds a bookmark is no match of a typed text.
            if (query.isBlank()) {
                Tile(
                    title = stringResource(R.string.kako_home_bookmarks_add),
                    layout = layout,
                    topSiteColors = topSiteColors,
                    onClick = { scope.launch { offer(context, storage, change) } },
                    onLongClick = null,
                ) {
                    Icon(
                        painter = painterResource(iconsR.drawable.mozac_ic_plus_24),
                        contentDescription = null,
                        tint = topSiteColors.titleTextColor,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Tile(
    title: String,
    layout: TopSitesRowLayout,
    topSiteColors: TopSiteColors,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    width: Dp = layout.itemWidth,
    icon: @Composable () -> Unit,
) {
    Column(
        modifier =
            Modifier.width(width)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(modifier = Modifier.height(TOP_SITES_ITEM_TOP_SPACING))

        Card(
            modifier = Modifier.size(layout.faviconCardSize),
            shape = CircleShape,
            colors = CardDefaults.cardColors(containerColor = topSiteColors.faviconCardBackgroundColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { icon() }
        }

        Spacer(modifier = Modifier.height(TOP_SITES_ITEM_BOTTOM_SPACING))

        TopSiteItemText(
            title = title,
            maxTitleLines = 2,
            isSponsored = false,
            topSiteColors = topSiteColors,
            itemWidth = width,
        )
    }
}

/** The choices of a long press on the bookmark at [index] of [count]. */
private fun arrange(
    context: Context,
    storage: BookmarksStorage,
    bookmark: BookmarkNode,
    index: Int,
    count: Int,
    change: (suspend () -> Unit) -> Unit,
) {
    val parent = bookmark.parentGuid ?: return
    val choices = mutableListOf<Pair<Int, suspend () -> Unit>>()
    if (index > 0) {
        choices += R.string.kako_home_bookmarks_first to { HomeBookmarks.move(storage, bookmark, parent, 0u) }
        choices +=
            R.string.kako_home_bookmarks_left to { HomeBookmarks.move(storage, bookmark, parent, (index - 1).toUInt()) }
    }
    if (index < count - 1) {
        choices +=
            R.string.kako_home_bookmarks_right to { HomeBookmarks.move(storage, bookmark, parent, (index + 1).toUInt()) }
        choices += R.string.kako_home_bookmarks_last to { HomeBookmarks.move(storage, bookmark, parent, null) }
    }
    choices += R.string.kako_home_bookmarks_off to { HomeBookmarks.move(storage, bookmark, MOBILE_ROOT, null) }
    choices += R.string.kako_home_bookmarks_delete to { storage.deleteNode(bookmark.guid) }

    runCatching {
        AlertDialog.Builder(context)
            .setTitle(bookmark.title?.takeIf { it.isNotBlank() } ?: bookmark.url)
            .setItems(choices.map { context.getString(it.first) }.toTypedArray()) { _, which ->
                change(choices[which].second)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
            .applyKakoBorder()
            .show()
    }
}

/** Offers the bookmarks that are not on the row, newest first; the one picked is moved into the directory. */
private suspend fun offer(context: Context, storage: BookmarksStorage, change: (suspend () -> Unit) -> Unit) {
    val directory = HomeBookmarks.directory(context, storage, create = false)
    val others =
        storage.getRecentBookmarks(OFFERED).getOrDefault(emptyList())
            .filter { it.url != null && it.parentGuid != directory }
    val builder = AlertDialog.Builder(context).setTitle(R.string.kako_home_bookmarks_add_title)
    if (others.isEmpty()) {
        builder.setMessage(R.string.kako_home_bookmarks_none).setPositiveButton(android.R.string.ok, null)
    } else {
        val labels = others.map { it.title?.takeIf { title -> title.isNotBlank() } ?: it.url.orEmpty() }
        builder
            .setItems(labels.toTypedArray()) { _, which ->
                change {
                    HomeBookmarks.directory(context, storage, create = true)?.let {
                        HomeBookmarks.move(storage, others[which], it, null)
                    }
                }
            }
            .setNegativeButton(android.R.string.cancel, null)
    }
    runCatching { builder.create().applyKakoBorder().show() }
}
