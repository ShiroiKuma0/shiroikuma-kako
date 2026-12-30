/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import android.util.Log
import androidx.annotation.MainThread
import androidx.core.content.edit
import androidx.core.net.toUri
import mozilla.components.ExperimentalAndroidComponentsApi
import mozilla.components.concept.engine.preferences.Branch
import org.json.JSONObject
import org.mozilla.fenix.ext.components
import java.net.IDN

/**
 * A zoom per site, with reflow, as the desktop has it: the app side. It keeps the values and hands
 * all of them to the engine (`KakoSiteZoom.sys.mjs`), which gives a page its zoom as it arrives.
 *
 * The key is the exact host, as on the desktop. The values are percent, in a preferences file of
 * their own, which the app-data backup takes along with every other one. A site at 100 % has no
 * entry.
 *
 * A private tab uses the stored values. A change made in one is kept in memory only, and is
 * forgotten with the last private tab.
 *
 * The engine multiplies the zoom with the global font size; the percent here is the site's own part.
 */
object KakoSiteZoom {
    const val NORMAL = 100

    /** The steps of the desktop (`toolkit.zoomManager.zoomValues`), up to the 400 % Android allows. */
    private val STEPS = listOf(30, 50, 67, 80, 90, 100, 110, 120, 133, 150, 170, 200, 240, 300, 400)

    private const val TAG = "KakoSiteZoom"
    private const val STORE = "kako_site_zoom"

    /** Must stay in step with `PREF` in `KakoSiteZoom.sys.mjs`. */
    private const val PREF = "kako.zoom.sites"

    private var app: Context? = null
    private val inPrivate = mutableMapOf<String, Int>()

    /** Called once, from the application: hands the values over and watches for the last private tab. */
    @MainThread
    fun start(context: Context) {
        val application = context.applicationContext
        app = application
        hand()
        application.components.core.store.observeManually { state ->
            if (inPrivate.isNotEmpty() && state.tabs.none { it.content.private }) {
                inPrivate.clear()
                hand()
            }
        }.resume()
    }

    /** The host a page's zoom is kept under, in the form the engine has it; null when it has none. */
    fun hostOf(url: String): String? {
        val uri = url.toUri()
        if (uri.scheme?.lowercase() !in setOf("http", "https")) return null
        val host = uri.host?.removeSurrounding("[", "]")?.takeIf { it.isNotEmpty() } ?: return null
        // The address of a tab is written for reading; the engine's host is the ASCII one.
        return runCatching { IDN.toASCII(host, IDN.ALLOW_UNASSIGNED) }.getOrDefault(host).lowercase()
    }

    /** The host as it is read, not as the engine writes it. */
    fun readable(host: String): String = runCatching { IDN.toUnicode(host) }.getOrDefault(host)

    fun percent(host: String, private: Boolean): Int =
        inPrivate[host].takeIf { private } ?: store()?.getInt(host, NORMAL) ?: NORMAL

    @MainThread
    fun set(host: String, percent: Int, private: Boolean) {
        val store = store() ?: return
        when {
            private -> inPrivate[host] = percent
            percent == NORMAL -> store.edit { remove(host) }
            else -> store.edit { putInt(host, percent) }
        }
        hand()
    }

    /** The next step up or down from [percent], or [percent] itself at the end. */
    fun step(percent: Int, up: Boolean): Int =
        (if (up) STEPS.firstOrNull { it > percent } else STEPS.lastOrNull { it < percent }) ?: percent

    /** Every site with a stored zoom, by name. */
    fun sites(): List<String> = store()?.all.orEmpty().filterValues { it is Int }.keys.sorted()

    @MainThread
    fun clear() {
        inPrivate.clear()
        store()?.edit { clear() }
        hand()
    }

    private fun store() = app?.getSharedPreferences(STORE, Context.MODE_PRIVATE)

    @OptIn(ExperimentalAndroidComponentsApi::class)
    private fun hand() {
        val application = app ?: return
        fun factors(percents: Map<String, *>) = JSONObject().apply {
            percents.forEach { (host, percent) -> if (percent is Int) put(host, percent / NORMAL.toDouble()) }
        }
        val value = JSONObject()
            .put("normal", factors(store()?.all.orEmpty()))
            .put("private", factors(inPrivate))
        // The DEFAULT branch is not written to prefs.js: what a private tab chose stays in memory.
        application.components.core.engine.setBrowserPref(
            PREF,
            value.toString(),
            Branch.DEFAULT,
            onSuccess = {},
            onError = { Log.e(TAG, "the engine did not take the zoom of the sites", it) },
        )
    }
}
