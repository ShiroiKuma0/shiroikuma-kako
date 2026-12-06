/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.tabstray.redux.state

/** The different pages in the Tab Manager. */
enum class Page {

    /** The page that displays normal tabs. */
    NormalTabs,

    /** The page that displays private tabs. */
    PrivateTabs,

    /** The page that displays Tab Groups. */
    TabGroups,

    /** The page that displays Synced Tabs. */
    SyncedTabs,

    /** Fork: the page that displays the normal WireGuard tabs. */
    WgTabs,

    /** Fork: the page that displays the private WireGuard tabs. */
    PrivateWgTabs;

    companion object {
        /**
         * Returns the visible [Page]s in tray order.
         *
         * Fork: the page of private WireGuard tabs stands directly to the right of the private
         * page, and the page of WireGuard tabs directly to the right of the normal one.
         *
         * @param shouldShowTabGroupsPage Whether the tab groups page should be included.
         */
        fun visiblePages(shouldShowTabGroupsPage: Boolean): List<Page> =
            listOfNotNull(
                PrivateTabs,
                PrivateWgTabs,
                NormalTabs,
                WgTabs,
                TabGroups.takeIf { shouldShowTabGroupsPage },
                SyncedTabs,
            )

        /**
         * Returns the [Page] that corresponds to the [position].
         *
         * @param position The index of the page.
         * @param shouldShowTabGroupsPage Whether the tab groups page should be included.
         */
        fun positionToPage(position: Int, shouldShowTabGroupsPage: Boolean = false): Page =
            visiblePages(shouldShowTabGroupsPage).getOrElse(position) { SyncedTabs }

        /**
         * Returns the visual index that corresponds to the [page].
         *
         * @param page The [Page] whose visual index is being looked-up.
         * @param shouldShowTabGroupsPage Whether the tab groups page should be included.
         */
        fun pageToPosition(page: Page, shouldShowTabGroupsPage: Boolean = false): Int {
            val pages = visiblePages(shouldShowTabGroupsPage)
            // A hidden tab groups page falls back on the normal page, as upstream had it.
            return pages.indexOf(page).takeIf { it >= 0 } ?: pages.indexOf(NormalTabs)
        }

        /** Fork: the page a tab is on — its WireGuard page when it is a WireGuard tab. */
        fun of(private: Boolean, wireGuard: Boolean): Page =
            when {
                private && wireGuard -> PrivateWgTabs
                private -> PrivateTabs
                wireGuard -> WgTabs
                else -> NormalTabs
            }
    }
}
