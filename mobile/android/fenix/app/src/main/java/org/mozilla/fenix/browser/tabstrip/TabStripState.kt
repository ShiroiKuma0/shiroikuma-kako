/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.browser.tabstrip

import android.content.Context
import android.graphics.Bitmap
import mozilla.components.browser.state.selector.getNormalOrPrivateTabs
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.state.BrowserState
import mozilla.components.browser.state.state.TabSessionState
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components

private const val MAX_TABS_WITH_CLOSE_BUTTON_VISIBLE = 7

/**
 * The ui state of the tabs strip.
 *
 * @property tabs The list of [TabStripItem].
 * @property isPrivateMode Whether or not the browser is in private mode.
 * @property tabCounterMenuItems The list of [TabCounterMenuItem]s to be displayed in the tab counter menu.
 * @property privateTabs Fork: the private tabs, the strip's second line. [tabs] holds the ordinary tabs only,
 *   whatever the browsing mode.
 */
data class TabStripState(
    val tabs: List<TabStripItem>,
    val isPrivateMode: Boolean,
    val tabCounterMenuItems: List<TabCounterMenuItem>,
    val privateTabs: List<TabStripItem> = emptyList(),
) {

    val menuItems
        get() = tabCounterMenuItems.map { it.toMenuItem() }

    companion object {
        val initial =
            TabStripState(
                tabs = emptyList(),
                isPrivateMode = false,
                tabCounterMenuItems = emptyList(),
            )
    }
}

/**
 * The ui state of a tab.
 *
 * @property id The id of the tab.
 * @property title The title of the tab.
 * @property url The url of the tab.
 * @property icon The icon of the tab.
 * @property isPrivate Whether or not the tab is private.
 * @property isSelected Whether or not the tab is selected.
 * @property isCloseButtonVisible Whether or not the close button is visible.
 */
data class TabStripItem(
    val id: String,
    val title: String,
    val url: String,
    val icon: Bitmap? = null,
    val isPrivate: Boolean,
    val isSelected: Boolean,
    val isCloseButtonVisible: Boolean = true,
    // Fork: set on a WireGuard tab; the strip draws a badge in front of the title.
    val isWireGuard: Boolean = false,
)

/**
 * Converts [BrowserState] to [TabStripState] that contains the information needed to render the tabs strip.
 * [TabStripState.isPrivateMode] is determined by the selected tab's privacy state when [isSelectDisabled] is false.
 * Otherwise, the private mode is determined by [isPossiblyPrivateMode].
 *
 * @param isSelectDisabled When true, the tabs will show as unselected.
 * @param isPossiblyPrivateMode Whether or not the browser is in private mode.
 * @param addTab Invoked when conditions are met for adding a new normal browsing mode tab.
 * @param closeTab Invoked when close tab is clicked.
 */
internal fun BrowserState.toTabStripState(
    isSelectDisabled: Boolean,
    isPossiblyPrivateMode: Boolean,
    addTab: () -> Unit,
    closeTab: (isPrivate: Boolean, numberOfTabs: Int) -> Unit,
): TabStripState {
    val isPrivateMode =
        if (isSelectDisabled) {
            isPossiblyPrivateMode
        } else {
            selectedTab?.content?.private == true
        }

    // Fork: both kinds are always shown (白い熊, 2026-12-09) — the ordinary tabs as the first line, the private
    // ones as a second line under it. Upstream showed the kind of the selected tab only.
    val normalTabs = getNormalOrPrivateTabs(private = false)
    val privateTabs = getNormalOrPrivateTabs(private = true)
    val tabs = if (isPrivateMode) privateTabs else normalTabs

    fun List<TabSessionState>.toItems() = map {
        it.toTabStripItem(
            isSelectDisabled = isSelectDisabled,
            selectedTabId = selectedTabId,
            showCloseButtonOnUnselectedTabs = size <= MAX_TABS_WITH_CLOSE_BUTTON_VISIBLE,
        )
    }

    return TabStripState(
        tabs = normalTabs.toItems(),
        privateTabs = privateTabs.toItems(),
        isPrivateMode = isPrivateMode,
        tabCounterMenuItems =
            mapToMenuItems(
                isSelectEnabled = !isSelectDisabled,
                isPrivateMode = isPrivateMode,
                addTab = addTab,
                closeTab = closeTab,
                numberOfTabs = tabs.size,
            ),
    )
}

private fun mapToMenuItems(
    isSelectEnabled: Boolean,
    isPrivateMode: Boolean,
    addTab: () -> Unit,
    closeTab: (isPrivate: Boolean, numberOfTabs: Int) -> Unit,
    numberOfTabs: Int,
): List<TabCounterMenuItem> = buildList {
    if (isSelectEnabled || isPrivateMode) {
        add(TabCounterMenuItem.IconItem.NewTab(onClick = addTab))
    }

    if (isSelectEnabled) {
        add(TabCounterMenuItem.Divider)
        add(TabCounterMenuItem.IconItem.CloseTab(onClick = { closeTab(isPrivateMode, numberOfTabs) }))
    }
}

private fun TabSessionState.toTabStripItem(
    isSelectDisabled: Boolean,
    selectedTabId: String?,
    showCloseButtonOnUnselectedTabs: Boolean,
): TabStripItem {
    val isSelected = !isSelectDisabled && id == selectedTabId
    return TabStripItem(
        id = id,
        title = content.title.ifBlank { content.url },
        url = content.url,
        icon = content.icon,
        isPrivate = content.private,
        isSelected = isSelected,
        isCloseButtonVisible = showCloseButtonOnUnselectedTabs || isSelected,
        isWireGuard = org.mozilla.fenix.kako.KakoWgTabs.isWg(contextId),
    )
}

/**
 * Fork: the height of the tab strip in pixels — one line, and a second one while private tabs exist. Whoever
 * makes room for the strip asks here, not the dimension.
 */
internal fun tabStripHeightPx(context: Context): Int {
    val resources = context.resources
    val hasPrivateTabs = context.components.core.store.state.getNormalOrPrivateTabs(private = true).isNotEmpty()
    return resources.getDimensionPixelSize(R.dimen.tab_strip_height) +
        if (hasPrivateTabs) resources.getDimensionPixelSize(R.dimen.kako_tab_strip_private_line_height) else 0
}
