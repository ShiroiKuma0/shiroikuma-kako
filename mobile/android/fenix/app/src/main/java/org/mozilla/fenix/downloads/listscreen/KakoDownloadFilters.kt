/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.downloads.listscreen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import org.mozilla.fenix.R
import org.mozilla.fenix.downloads.listscreen.store.DownloadUIAction
import org.mozilla.fenix.downloads.listscreen.store.DownloadUIState
import org.mozilla.fenix.downloads.listscreen.store.DownloadUIStore
import org.mozilla.fenix.downloads.listscreen.store.FileItem.ContentTypeFilter
import org.mozilla.fenix.downloads.listscreen.store.KakoDownloadSort
import org.mozilla.fenix.kako.KakoFilterChip
import org.mozilla.fenix.kako.KakoFilterGroup
import org.mozilla.fenix.kako.KakoFilterStore
import org.mozilla.fenix.kako.KakoSlot
import mozilla.components.ui.icons.R as iconsR

/** 白い熊 火狐: what the downloads list hands to the filter look. */

internal const val KAKO_FILTER_SCREEN = "downloads"
internal const val KAKO_FOLD_UNDER_KEY = "kako-fold-under"
private const val GROUP_TYPE = "type"
private const val GROUP_SORT = "sort"

/** The types stand in the row while nothing is on, as upstream's chips did. */
internal val kakoDownloadDefaultPins =
    ContentTypeFilter.interestingContentTypes.map { "$GROUP_TYPE/${it.name}" }

private fun ContentTypeFilter.icon(): Int =
    when (this) {
        ContentTypeFilter.All -> iconsR.drawable.mozac_ic_more_grid_24
        ContentTypeFilter.Image -> iconsR.drawable.mozac_ic_image_24
        ContentTypeFilter.Video -> iconsR.drawable.mozac_ic_play_fill_24
        ContentTypeFilter.Document -> iconsR.drawable.mozac_ic_page_portrait_24
        ContentTypeFilter.Other -> iconsR.drawable.mozac_ic_save_file_24
    }

private fun ContentTypeFilter.colour(): KakoSlot =
    when (this) {
        ContentTypeFilter.All -> KakoSlot.FILTER_BASE
        ContentTypeFilter.Image -> KakoSlot.FILTER_IMAGE
        ContentTypeFilter.Video -> KakoSlot.FILTER_VIDEO
        ContentTypeFilter.Document -> KakoSlot.FILTER_DOCUMENT
        ContentTypeFilter.Other -> KakoSlot.FILTER_OTHER
    }

/**
 * The groups of the downloads list: the type, where the downloads are of more than one, and the
 * order. The order is kept across visits; the type is not, as upstream did not keep it.
 *
 * @param onChanged Invoked after a choice, for the list to go back to its top.
 */
@Composable
internal fun kakoDownloadFilterGroups(
    uiState: DownloadUIState,
    store: DownloadUIStore,
    onChanged: () -> Unit,
): List<KakoFilterGroup> {
    val context = LocalContext.current.applicationContext
    LaunchedEffect(Unit) {
        val stored = KakoFilterStore.text(context, KAKO_FILTER_SCREEN, GROUP_SORT)
        KakoDownloadSort.entries.firstOrNull { it.name == stored }?.let {
            store.dispatch(DownloadUIAction.KakoSortSelected(it))
        }
    }
    val groups = mutableListOf<KakoFilterGroup>()
    if (uiState.filtersToDisplay.isNotEmpty()) {
        val counts = uiState.kakoTypeCounts
        groups +=
            KakoFilterGroup(
                id = GROUP_TYPE,
                label = stringResource(R.string.kako_filter_group_type),
                icon = iconsR.drawable.mozac_ic_more_grid_24,
                colour = KakoSlot.FILTER_BASE,
                chips =
                    uiState.filtersToDisplay.map { type ->
                        KakoFilterChip(
                            id = type.name,
                            label = stringResource(type.stringRes),
                            icon = type.icon(),
                            colour = type.colour(),
                            count = if (type == ContentTypeFilter.All) counts.values.sum() else counts[type] ?: 0,
                        )
                    },
                chosen = uiState.selectedContentTypeFilter.name,
                default = ContentTypeFilter.All.name,
                isState = true,
                help = stringResource(R.string.kako_filter_help_type),
                onChoose = { id ->
                    ContentTypeFilter.entries.firstOrNull { it.name == id }?.let {
                        store.dispatch(DownloadUIAction.ContentTypeSelected(it))
                        onChanged()
                    }
                },
            )
    }
    val sortLabels =
        mapOf(
            KakoDownloadSort.NEWEST to R.string.kako_filter_sort_newest,
            KakoDownloadSort.NAME to R.string.kako_filter_sort_name,
            KakoDownloadSort.SIZE to R.string.kako_filter_sort_size,
        )
    groups +=
        KakoFilterGroup(
            id = GROUP_SORT,
            label = stringResource(R.string.kako_filter_group_sort),
            icon = iconsR.drawable.mozac_ic_sort_24,
            colour = KakoSlot.FILTER_BASE,
            chips =
                KakoDownloadSort.entries.map { sort ->
                    KakoFilterChip(
                        id = sort.name,
                        label = stringResource(sortLabels.getValue(sort)),
                        icon = iconsR.drawable.mozac_ic_sort_24,
                        colour = KakoSlot.FILTER_BASE,
                    )
                },
            chosen = uiState.kakoSort.name,
            default = KakoDownloadSort.NEWEST.name,
            help = stringResource(R.string.kako_filter_help_sort),
            onChoose = { id ->
                KakoDownloadSort.entries.firstOrNull { it.name == id }?.let {
                    KakoFilterStore.setText(context, KAKO_FILTER_SCREEN, GROUP_SORT, it.name)
                    store.dispatch(DownloadUIAction.KakoSortSelected(it))
                    onChanged()
                }
            },
        )
    return groups
}
