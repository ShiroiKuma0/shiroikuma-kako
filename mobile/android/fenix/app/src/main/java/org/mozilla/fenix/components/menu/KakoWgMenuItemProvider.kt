/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.menu

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.compose.base.text.Text
import mozilla.components.compose.menu.data.MenuItem
import mozilla.components.compose.menu.data.MenuItemSummary
import mozilla.components.compose.menu.data.MenuItemTitle
import mozilla.components.compose.menu.data.StandardMenuItem
import mozilla.components.compose.menu.store.MenuEvent
import mozilla.components.compose.menu.ui.MenuItemIconRes
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.kako.KakoWgPicker
import org.mozilla.fenix.kako.KakoWgTabs

/**
 * Fork: 白い熊 火狐. The row of the menu that says which WireGuard tunnel the tab goes through, and
 * opens the choice of another one, or of none ([KakoWgPicker.forTab]). Shown for a tab only.
 *
 * @param context The activity, over which the choice is shown once the menu is closed.
 * @param browserStore [BrowserStore] holding the tab.
 * @param target [MenuTarget] the menu is shown for.
 */
class KakoWgMenuItemProvider(
    private val context: Context,
    private val browserStore: BrowserStore,
    private val target: MenuTarget,
) : MenuItemProvider {

    /** The event of a tap on the row. */
    data object PickTunnel : MenuEvent

    override val itemsFlow: StateFlow<List<MenuItem>> = MutableStateFlow(items())

    private fun items(): List<MenuItem> {
        val item =
            StandardMenuItem(
                title = MenuItemTitle(Text.Resource(R.string.kako_wg_menu_row)),
                icon = MenuItemIconRes(iconsR.drawable.mozac_ic_globe_24),
                trailingIcon = iconsR.drawable.mozac_ic_chevron_right_24,
            )
        return when (target) {
            MenuTarget.CustomizeMenu -> listOf(item)
            MenuTarget.BrowserTab -> {
                val tab = target.browserSessionFrom(browserStore.state) ?: return emptyList()
                val profile = KakoWgTabs.profileOf(tab.contextId)
                listOf(
                    item.copy(
                        summary =
                            MenuItemSummary(
                                profile?.let { Text.String(it) } ?: Text.Resource(R.string.kako_wg_pick_none)
                            ),
                        onClickEvent = PickTunnel,
                    )
                )
            }
            else -> emptyList()
        }
    }

    override fun handles(event: MenuEvent) = event == PickTunnel

    override fun onEvent(event: MenuEvent, menu: MenuHost) {
        val tabId = target.browserSessionFrom(browserStore.state)?.id ?: return
        // The choice is shown over the browser, not over the menu: the activity outlives the menu,
        // which is closed first.
        menu.dismiss()
        KakoWgPicker.forTab(context, tabId)
    }
}
