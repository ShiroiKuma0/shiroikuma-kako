/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.tabstray.ui.tabpage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import mozilla.components.compose.draggable.ItemInteractionHandler
import org.mozilla.fenix.R
import org.mozilla.fenix.kako.KakoWgTabs
import org.mozilla.fenix.pbmlock.UnlockPrivateTabsTrayScreen
import org.mozilla.fenix.tabstray.data.TabsTrayItem
import org.mozilla.fenix.tabstray.redux.state.TabsTrayState.Mode
import org.mozilla.fenix.tabstray.redux.state.TabsTrayState.PrivateBrowsingState
import org.mozilla.fenix.tabstray.redux.state.TabsTrayState.TabsTrayConfig
import org.mozilla.fenix.theme.FirefoxTheme

private val EmptyPageWidth = 240.dp

/**
 * Fork: a page of the tab manager that lists WireGuard tabs only — the normal ones, or the
 * private ones when [private] is set. The tabs of these two pages are on no other page.
 *
 * @param state The tabs of the page and the selected index; `isLocked` is the private lock.
 * @param private Whether this is the page of the private WireGuard tabs.
 * @param config The current snapshot of [TabsTrayConfig].
 * @param onTabClose Invoked when the user clicks to close a tab.
 * @param onItemClick Invoked when the user clicks on a tab.
 * @param onItemLongClick Invoked when the user long clicks on a tab.
 * @param itemInteractionHandler Handles tab interactions such as moves and drag and drop.
 * @param onUnlockPbmClick Invoked when user clicks on Unlock button.
 */
@Suppress("LongParameterList")
@Composable
internal fun KakoWgTabsPage(
    state: PrivateBrowsingState,
    private: Boolean,
    config: TabsTrayConfig,
    onTabClose: (TabsTrayItem.Tab) -> Unit,
    onItemClick: (TabsTrayItem) -> Unit,
    onItemLongClick: (TabsTrayItem) -> Unit,
    itemInteractionHandler: ItemInteractionHandler,
    onUnlockPbmClick: () -> Unit,
) {
    when {
        state.tabs.isEmpty() -> EmptyWgTabsPage(private = private)

        private && state.isLocked -> UnlockPrivateTabsTrayScreen { onUnlockPbmClick() }

        else -> {
            TabLayout(
                tabs = state.tabs,
                displayTabsInGrid = config.displayTabsInGrid,
                itemInteractionHandler = itemInteractionHandler,
                selectedItemIndex = state.selectedItemIndex,
                selectionMode = Mode.Normal,
                onTabClose = onTabClose,
                onItemClick = onItemClick,
                onItemLongClick = onItemLongClick,
                onEditTabGroupClick = {},
                onCloseTabGroupClick = {},
                onShareTabGroupClick = {},
                onDeleteTabGroupClick = {},
                onUngroupTabGroupClick = {},
                onTabGroupOnboardingDismiss = {},
                dragAndDropEnabled = false,
                displayTabGroupOnboarding = false,
                focusEnabled = true,
                liveReorderEnabled = true,
            )
        }
    }
}

@Composable
private fun EmptyWgTabsPage(private: Boolean) {
    val profile = KakoWgTabs.profile(LocalContext.current)
    EmptyTabPage {
        Column(
            modifier = Modifier.width(EmptyPageWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = KakoWgTabs.MARK,
                fontWeight = FontWeight.Bold,
                style = FirefoxTheme.typography.headline5,
            )

            Text(
                text =
                    stringResource(
                        if (private) R.string.kako_wg_empty_private_title else R.string.kako_wg_empty_title,
                    ),
                textAlign = TextAlign.Center,
                style = FirefoxTheme.typography.headline7,
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text =
                    if (profile.isEmpty()) {
                        stringResource(R.string.kako_wg_empty_no_profile)
                    } else {
                        stringResource(R.string.kako_wg_empty_desc, profile)
                    },
                textAlign = TextAlign.Center,
                style = FirefoxTheme.typography.caption,
            )
        }
    }
}
