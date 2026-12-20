/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.settings.logins.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.mozilla.fenix.R
import org.mozilla.fenix.kako.KakoFilterChip
import org.mozilla.fenix.kako.KakoFilterGroup
import org.mozilla.fenix.kako.KakoSlot
import mozilla.components.ui.icons.R as iconsR

/** 白い熊 火狐: what the list of saved passwords hands to the filter look — its two orders. */

internal const val KAKO_LOGINS_SCREEN = "logins"
private const val GROUP_SORT = "sort"

internal val kakoLoginsDefaultPins = listOf("$GROUP_SORT/${LoginsSortOrder.LastUsed.asString}")

/** A saved password has no states, so the one group is "Sort by"; upstream keeps the choice. */
@Composable
internal fun kakoLoginsFilterGroups(
    sortOrder: LoginsSortOrder,
    dispatch: (LoginsAction) -> Unit,
): List<KakoFilterGroup> {
    val orders =
        listOf(
            Triple(
                LoginsSortOrder.Alphabetical,
                R.string.kako_filter_sort_name,
                LoginsListSortMenuAction.OrderByNameClicked,
            ),
            Triple(
                LoginsSortOrder.LastUsed,
                R.string.kako_filter_sort_last_used,
                LoginsListSortMenuAction.OrderByLastUsedClicked,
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
            default = LoginsSortOrder.default.asString,
            help = stringResource(R.string.kako_filter_help_sort),
            onChoose = { id -> orders.firstOrNull { it.first.asString == id }?.let { dispatch(it.third) } },
        ),
    )
}
