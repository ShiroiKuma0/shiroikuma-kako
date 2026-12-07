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
import org.mozilla.fenix.R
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
        val download =
                DownloadState(
                    url = asked.url,
                    fileName = asked.fileName,
                    userAgent = header("User-Agent"),
                    referrerUrl = header("Referer"),
                    skipConfirmation = true,
                    // Where the browser's own downloads go — the directory of its settings. Left
                    // out, the file landed in the public Downloads directory whatever was set.
                    directoryPath =
                        mozilla.components.support.utils.DefaultDownloadFileUtils(
                            context = app,
                            downloadLocation = {
                                org.mozilla.fenix.settings.downloads.DownloadLocationManager(
                                    app.components.settings,
                                    app.contentResolver,
                                ).defaultLocation
                            },
                        ).currentDownloadLocation,
                    private = asked.private,
                    // A download asked for over a WireGuard tab goes through that tab's tunnel.
                    contextId = asked.contextId,
                )
        app.components.core.store.dispatch(DownloadAction.AddDownloadAction(download))
        announce(app, download)
        return null
    }

    /**
     * Says in the app that the download began and how it ended. The download service's own
     * notification is a silent one in the shade, and the dialog an ordinary download ends with
     * belongs to the tab that started it — a download an extension asked for has no such tab,
     * and left no sign at all (白い熊, 2026-12-08: "nothing happens").
     */
    private fun announce(app: Context, download: DownloadState) {
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        fun say(text: Int, name: String?) = main.post {
            KakoHints.toast(app, app.getString(text, name ?: download.url.substringAfterLast('/')), long = true)
        }
        say(R.string.kako_ext_download_started, download.fileName)
        val store = app.components.core.store
        var subscription: mozilla.components.lib.state.Store.Subscription<*, *>? = null
        var done = false
        subscription = store.observeManually { state ->
            val now = state.downloads[download.id]
            val text = when (now?.status) {
                DownloadState.Status.COMPLETED -> R.string.kako_ext_download_done
                DownloadState.Status.FAILED -> R.string.kako_ext_download_failed
                DownloadState.Status.CANCELLED -> R.string.kako_ext_download_failed
                else -> null
            }
            if (text != null && !done) {
                done = true
                say(text, now?.fileName)
                main.post { subscription?.unsubscribe() }
            }
        }.also { it.resume() }
    }
}
