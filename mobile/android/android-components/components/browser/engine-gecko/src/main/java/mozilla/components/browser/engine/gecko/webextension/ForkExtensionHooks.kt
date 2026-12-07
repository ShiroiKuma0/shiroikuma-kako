/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.browser.engine.gecko.webextension

import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoWebExecutor
import java.util.concurrent.atomic.AtomicInteger
import org.mozilla.geckoview.WebExtension as GeckoNativeWebExtension

/**
 * Fork: what an extension does on behalf of a tab is bound to that tab's session context.
 *
 * An extension's popup, a tab it opens and a download it asks for name no tab, and upstream
 * gives them no session context; over a tab that has one (a WireGuard tab) they would load
 * beside it, outside its tunnel and its cookie jar. The app says here which context the
 * selected tab has, and serves the downloads API, which upstream leaves unanswered.
 */
object ForkExtensionHooks {
    /** The session context of a tab, and whether the tab is private. */
    data class TabContext(val contextId: String, val private: Boolean)

    /** A download an extension asked for through `downloads.download`. */
    data class Download(
        val url: String,
        val fileName: String?,
        val headers: Map<String, String>,
        val private: Boolean,
        val contextId: String?,
    )

    /**
     * The context of the selected tab when that tab has one that binds what is opened over it,
     * else null. Set by the app.
     */
    @Volatile
    var selectedTabContext: () -> TabContext? = { null }

    /**
     * Starts a download; returns null when it was started, else why it was not. Set by the app.
     */
    @Volatile
    var onDownload: ((Download) -> String?)? = null

    // Ids must not repeat within a run; the seconds keep them apart across runs as well.
    private val nextId = AtomicInteger((System.currentTimeMillis() / 1000).toInt() and 0x3fffffff)

    /** An engine session for something [extension]s open over the selected tab. */
    fun contextOrNull(): TabContext? = try {
        selectedTabContext()
    } catch (e: RuntimeException) {
        null
    }

    /** Answers `downloads.download`: always with a result or an error, never with silence. */
    internal fun download(
        runtime: GeckoRuntime,
        request: GeckoNativeWebExtension.DownloadRequest,
    ): GeckoResult<GeckoNativeWebExtension.DownloadInitData> {
        val hook = onDownload ?: return refuse("downloads.download is not available")
        val web = request.request
        if (!web.method.equals("GET", ignoreCase = true)) {
            return refuse("downloads.download: only GET is supported")
        }
        val tab = contextOrNull()
        val fileName = request.filename?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
        val private = tab?.private
            ?: (request.downloadFlags and GeckoWebExecutor.FETCH_FLAGS_PRIVATE != 0)
        val error = try {
            hook(Download(web.uri, fileName, web.headers, private, tab?.contextId))
        } catch (e: RuntimeException) {
            e.message ?: e.javaClass.simpleName
        }
        if (error != null) {
            return refuse("downloads.download: $error")
        }
        return try {
            val download = runtime.webExtensionController.createDownload(nextId.incrementAndGet())
            val started = System.currentTimeMillis()
            val info = object : GeckoNativeWebExtension.Download.Info {
                override fun filename(): String = fileName.orEmpty()
                override fun startTime(): Long = started
            }
            GeckoResult.fromValue(GeckoNativeWebExtension.DownloadInitData(download, info))
        } catch (e: RuntimeException) {
            refuse("downloads.download: " + (e.message ?: e.javaClass.simpleName))
        }
    }

    private fun refuse(why: String): GeckoResult<GeckoNativeWebExtension.DownloadInitData> =
        GeckoResult.fromException(IllegalStateException(why))
}
