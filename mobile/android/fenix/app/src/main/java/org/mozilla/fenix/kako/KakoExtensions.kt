/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import mozilla.components.browser.engine.gecko.GeckoEngineSession
import mozilla.components.browser.engine.gecko.webextension.ForkExtensionHooks
import mozilla.components.browser.state.action.DownloadAction
import mozilla.components.browser.state.state.content.DownloadState
import mozilla.components.concept.engine.EngineSession
import org.mozilla.fenix.ext.components

/**
 * What an extension does over a WireGuard tab stays in that tab's tunnel: its popup, a tab it
 * opens and a download it asks for take the selected tab's session context. Also serves the
 * extensions' downloads API through the app's own download service.
 */
object KakoExtensions {
    fun install(context: Context) {
        val app = context.applicationContext
        ForkExtensionHooks.selectedTabContext = {
            val state = app.components.core.store.state
            state.tabs.firstOrNull { it.id == state.selectedTabId }
                ?.takeIf { KakoWgTabs.isWg(it.contextId) }
                ?.let { ForkExtensionHooks.TabContext(it.contextId.orEmpty(), it.content.private) }
        }
        ForkExtensionHooks.onDownload = { asked -> download(app, asked) }
    }

    /** The session context an engine session was made with, or null. */
    fun contextOf(session: EngineSession): String? = (session as? GeckoEngineSession)?.kakoContextId

    private fun download(app: Context, asked: ForkExtensionHooks.Download): String? {
        val scheme = asked.url.substringBefore(':', "").lowercase()
        if (scheme != "http" && scheme != "https") {
            return "only http and https addresses can be downloaded"
        }
        fun header(name: String): String? =
            asked.headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value
        app.components.core.store.dispatch(
            DownloadAction.AddDownloadAction(
                DownloadState(
                    url = asked.url,
                    fileName = asked.fileName,
                    userAgent = header("User-Agent"),
                    referrerUrl = header("Referer"),
                    skipConfirmation = true,
                    private = asked.private,
                    // A download asked for over a WireGuard tab goes through that tab's tunnel.
                    contextId = asked.contextId,
                ),
            ),
        )
        return null
    }
}
