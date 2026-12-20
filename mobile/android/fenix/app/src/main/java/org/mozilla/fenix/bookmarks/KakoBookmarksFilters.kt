/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.bookmarks

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.mozilla.fenix.R
import org.mozilla.fenix.kako.KakoFilterChip
import org.mozilla.fenix.kako.KakoFilterGroup
import org.mozilla.fenix.kako.KakoSlot
import mozilla.components.ui.icons.R as iconsR

/** 白い熊 火狐: what the bookmarks list hands to the filter look — its orders, nothing else. */

internal const val KAKO_BOOKMARKS_SCREEN = "bookmarks"
internal const val KAKO_BOOKMARKS_FOLD_UNDER_KEY = "kako-fold-under"
private const val GROUP_SORT = "sort"

internal val kakoBookmarksDefaultPins =
    listOf(
        "$GROUP_SORT/${BookmarksListSortOrder.Created(true).asString}",
        "$GROUP_SORT/${BookmarksListSortOrder.Positional.asString}",
    )

/** A bookmark has no states, so the one group is "Sort by"; upstream keeps the choice. */
@Composable
internal fun kakoBookmarksFilterGroups(
    sortOrder: BookmarksListSortOrder,
    dispatch: (BookmarksAction) -> Unit,
): List<KakoFilterGroup> {
    val orders =
        listOf(
            Triple(
                BookmarksListSortOrder.Alphabetical(true),
                R.string.kako_filter_sort_a_z,
                BookmarksListMenuAction.SortMenu.AtoZClicked,
            ),
            Triple(
                BookmarksListSortOrder.Alphabetical(false),
                R.string.kako_filter_sort_z_a,
                BookmarksListMenuAction.SortMenu.ZtoAClicked,
            ),
            Triple(
                BookmarksListSortOrder.Created(true),
                R.string.kako_filter_sort_newest,
                BookmarksListMenuAction.SortMenu.NewestClicked,
            ),
            Triple(
                BookmarksListSortOrder.Created(false),
                R.string.kako_filter_sort_oldest,
                BookmarksListMenuAction.SortMenu.OldestClicked,
            ),
            Triple(
                BookmarksListSortOrder.Positional,
                R.string.kako_filter_sort_custom,
                BookmarksListMenuAction.SortMenu.CustomSortClicked,
            ),
        )
    return listOf(
        KakoFilterGroup(
            id = GROUP_SORT,
            label = stringResource(R.string.kako_filter_group_sort),
            icon = iconsR.drawable.mozac_ic_sort_24,
            colour = KakoSlot.FILTER_BASE,
            chips =
                orders.map { (order, label, _) ->
                    KakoFilterChip(
                        id = order.asString,
                        label = stringResource(label),
                        icon = iconsR.drawable.mozac_ic_sort_24,
                        colour = KakoSlot.FILTER_BASE,
                    )
                },
            chosen = sortOrder.asString,
            default = BookmarksListSortOrder.default.asString,
            help = stringResource(R.string.kako_filter_help_sort),
            onChoose = { id -> orders.firstOrNull { it.first.asString == id }?.let { dispatch(it.third) } },
        ),
    )
}
