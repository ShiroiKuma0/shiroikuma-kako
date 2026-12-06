/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.components.menu.compose

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.findFragment
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.compose.base.theme.ForkIconRole
import mozilla.components.ui.icons.R as iconsR
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.kako.KakoWgPicker
import org.mozilla.fenix.kako.KakoWgTabs

/**
 * Fork: the row of the main menu that says which WireGuard tunnel the tab goes through, and
 * opens the choice of another one — or of none ([KakoWgPicker.forTab]).
 */
@Composable
internal fun KakoWgMenuItem() {
    val context = LocalContext.current
    val view = LocalView.current
    val tab = context.components.core.store.state.selectedTab ?: return
    MenuItem(
        label = stringResource(id = R.string.kako_wg_menu_row),
        description = KakoWgTabs.profileOf(tab.contextId) ?: stringResource(id = R.string.kako_wg_pick_none),
        beforeIconPainter = painterResource(id = iconsR.drawable.mozac_ic_globe_24),
        iconRole = ForkIconRole.CONNECT,
        opens = true,
        onClick = {
            // The choice is shown over the browser, not over the menu: the activity outlives
            // the menu, which is closed first.
            val activity = runCatching { view.findFragment<DialogFragment>() }.getOrNull()?.activity
            runCatching { view.findFragment<DialogFragment>().dismiss() }
            KakoWgPicker.forTab(activity ?: context, tab.id)
        },
    )
}
