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
import org.mozilla.fenix.kako.KakoSiteZoom
import org.mozilla.fenix.kako.KakoZoomBar

/**
 * Fork: 白い熊 火狐. The row of the menu that says how large the site of the tab is shown, and opens
 * the bar in which that is changed ([KakoZoomBar]). Shown for a tab that is at a web site only.
 *
 * @param context The activity, over which the bar is shown once the menu is closed.
 * @param browserStore [BrowserStore] holding the tab.
 * @param target [MenuTarget] the menu is shown for.
 */
class KakoZoomMenuItemProvider(
    private val context: Context,
    private val browserStore: BrowserStore,
    private val target: MenuTarget,
) : MenuItemProvider {

    /** The event of a tap on the row. */
    data object ShowZoom : MenuEvent

    override val itemsFlow: StateFlow<List<MenuItem>> = MutableStateFlow(items())

    private fun items(): List<MenuItem> {
        val item =
            StandardMenuItem(
                title = MenuItemTitle(Text.Resource(R.string.kako_zoom_menu_row)),
                icon = MenuItemIconRes(iconsR.drawable.mozac_ic_text_size_24),
                trailingIcon = iconsR.drawable.mozac_ic_chevron_right_24,
            )
        return when (target) {
            MenuTarget.CustomizeMenu -> listOf(item)
            MenuTarget.BrowserTab -> {
                val content = target.browserSessionFrom(browserStore.state)?.content ?: return emptyList()
                val host = KakoSiteZoom.hostOf(content.url) ?: return emptyList()
                val percent = KakoSiteZoom.percent(host, content.private)
                listOf(
                    item.copy(
                        summary = MenuItemSummary(Text.String(context.getString(R.string.kako_zoom_percent, percent))),
                        onClickEvent = ShowZoom,
                    )
                )
            }
            else -> emptyList()
        }
    }

    override fun handles(event: MenuEvent) = event == ShowZoom

    override fun onEvent(event: MenuEvent, menu: MenuHost) {
        val tabId = target.browserSessionFrom(browserStore.state)?.id ?: return
        menu.dismiss()
        KakoZoomBar.show(context, tabId)
    }
}
