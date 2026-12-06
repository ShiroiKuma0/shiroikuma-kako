/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.ext

import mozilla.components.browser.state.state.BrowserState
import mozilla.components.feature.tabs.TabsUseCases
import org.mozilla.fenix.kako.KakoWgTabs
import org.mozilla.fenix.utils.Settings

/**
 * Removes all the active normal tabs, leaving any inactive tabs open. Inactive tabs are also excluded when selecting a
 * fallback tab.
 *
 * @param state The [BrowserState] holding the currently open tabs.
 * @param settings [Settings] used to check whether the inactive tabs feature is enabled.
 * @return The number of tabs that were removed.
 */
fun TabsUseCases.removeAllActiveNormalTabs(state: BrowserState, settings: Settings): Int {
    val (activeTabs, inactiveTabs) = state.partitionNormalTabsByActiveTime(settings = settings)
    // Fork: WireGuard tabs are on pages of their own and are not closed with the normal ones.
    val tabIdsToRemove = activeTabs.filterNot { KakoWgTabs.isWg(it.contextId) }.map { it.id }

    removeTabs(ids = tabIdsToRemove, excludedFallbackTabIds = inactiveTabs.mapTo(mutableSetOf()) { it.id })

    return tabIdsToRemove.size
}

/**
 * Fork: closes all normal tabs, or all private ones, **except the WireGuard tabs** — those are on
 * pages of their own in the tab manager, and "close all" of a page closes what that page lists.
 *
 * @return The number of tabs closed.
 */
fun TabsUseCases.removeAllTabsButWireGuard(state: BrowserState, private: Boolean): Int {
    val ids =
        state.tabs
            .filter { it.content.private == private && !KakoWgTabs.isWg(it.contextId) }
            .map { it.id }
    removeTabs(ids = ids)
    return ids.size
}
