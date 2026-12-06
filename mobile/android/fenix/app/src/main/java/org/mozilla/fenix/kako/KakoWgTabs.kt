/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import mozilla.components.ExperimentalAndroidComponentsApi
import mozilla.components.concept.engine.preferences.Branch
import org.json.JSONObject
import org.mozilla.fenix.ext.components
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * WireGuard tabs: a tab that reaches the network only through one WireGuard profile of
 * 白い熊 考直 (kojiki), beside ordinary tabs that do not.
 *
 * kojiki routes per app, so it cannot tell one tab from another. It offers a CONNECT proxy on
 * the loopback interface per profile instead, and answers a broadcast with the port and the
 * credentials — but only to an app that is on that profile's list. A WireGuard tab is a tab
 * whose session context id is [CONTEXT_PREFIX] + the profile name; the engine side
 * (`KakoWgProxy.sys.mjs`) sends every channel of such a tab through the proxy and refuses the
 * channel when there is none. This object is the app side: it opens the tab and asks kojiki.
 *
 * **The password is never stored.** The answer goes to the engine as a preference on the
 * DEFAULT branch, which is not written to `prefs.js` and so reaches neither the profile on
 * disk nor an app-data backup. That is why kojiki is asked again at every start. Only the
 * profile *names* are remembered, to know what to ask for.
 */
object KakoWgTabs {
    /** String extra of a VIEW intent: the WireGuard profile (id or name) the link opens in. */
    const val EXTRA_PROFILE = "shiroikuma.kako.extra.WG_PROFILE"

    /** Must stay in step with `CONTEXT_PREFIX` in `KakoWgProxy.sys.mjs`, which holds its hex. */
    const val CONTEXT_PREFIX = "kako-wg:"

    private const val TAG = "KakoWgTabs"
    private const val PREF_BRANCH = "kako.wg.proxy."
    private const val KOJIKI_PACKAGE = "shiroikuma.kojiki"
    private const val KOJIKI_RECEIVER = "com.celzero.bravedns.receiver.KojikiGuardReceiver"
    private const val ACTION_QUERY = "com.celzero.bravedns.intent.action.KOJIKI_WG_PROXY"
    private const val ACTION_REPLY = "shiroikuma.kako.action.WG_PROXY_REPLY"

    // Names only — never anything the answer contained.
    private const val STORE = "kako_wg_tabs"
    private const val KEY_PROFILES = "profiles"
    private const val KEY_PROFILE = "profile"

    /** What stands for WireGuard on a tab and on the two pages of the tab manager. */
    const val MARK = "WG"

    /** request id -> the profile name it asked for. An answer with an unknown id is dropped. */
    private val asked = ConcurrentHashMap<String, String>()

    /** profile -> when it was last asked for (elapsed realtime), to ask once per event. */
    private val askedAt = ConcurrentHashMap<String, Long>()
    private const val ASK_AGAIN_AFTER_MS = 3000L

    @Volatile
    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val extras = intent.extras ?: return
            fun text(key: String): String = extras.getString(key).orEmpty()

            // Any app may send this action; only the answer to a question we put is taken.
            val profile = asked.remove(text("request_id")) ?: return
            val up = text("ok").toBoolean() && text("up").toBoolean() && text("kind") == "http"
            val port = text("port").toIntOrNull()
            val config = JSONObject()
            if (up && port != null && text("host").isNotEmpty()) {
                val credentials = "${text("user")}:${text("password")}".toByteArray()
                config.put("up", true)
                config.put("host", text("host"))
                config.put("port", port)
                config.put("auth", "Basic " + Base64.encodeToString(credentials, Base64.NO_WRAP))
            } else {
                config.put("up", false)
                config.put("state", text("state"))
                config.put("error", text("error"))
                Log.e(TAG, "no proxy for $profile: state=${text("state")} error=${text("error")}")
            }
            hand(context, profile, config)
        }
    }

    /** What marks a tab of that context in the toolbar and the tab manager, or null. */
    fun label(contextId: String?): String? =
        contextId?.takeIf { it.startsWith(CONTEXT_PREFIX) }?.let { "$MARK " + it.removePrefix(CONTEXT_PREFIX) }

    /** Whether a tab of that context is a WireGuard tab. */
    fun isWg(contextId: String?): Boolean = contextId?.startsWith(CONTEXT_PREFIX) == true

    /**
     * The profile the WireGuard pages of the tab manager open their tabs with — set once in the
     * UI settings — or the empty string.
     */
    fun profile(context: Context): String =
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getString(KEY_PROFILE, "").orEmpty()

    fun setProfile(context: Context, profile: String) {
        val app = context.applicationContext
        val name = profile.trim()
        app.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit { putString(KEY_PROFILE, name) }
        if (name.isNotEmpty()) {
            // Asked at once, so that a wrong name or a missing entry on kojiki's list shows now.
            remember(app, name)
            ask(app, name)
        }
    }

    /** The session context id of a tab bound to [profile]. */
    fun contextId(profile: String): String = CONTEXT_PREFIX + profile

    /** Opens [url] in a new tab bound to the WireGuard profile [profile], and asks for its proxy. */
    fun open(context: Context, url: String, profile: String, private: Boolean) {
        val app = context.applicationContext
        remember(app, profile)
        ask(app, profile)
        // The tab is opened at once: its channels wait in the engine for the answer, and are
        // refused when none comes. Nothing of it can leave before that.
        app.components.useCases.tabsUseCases.addTab(
            url = url,
            selectTab = true,
            contextId = contextId(profile),
            private = private,
        )
    }

    /** Asks for every profile a tab was ever opened with. Called at start and on each return. */
    fun askAll(context: Context) {
        val app = context.applicationContext
        app.getSharedPreferences(STORE, Context.MODE_PRIVATE)
            .getStringSet(KEY_PROFILES, emptySet())
            .orEmpty()
            .forEach { ask(app, it) }
    }

    private fun remember(app: Context, profile: String) {
        val store = app.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        val known = store.getStringSet(KEY_PROFILES, emptySet()).orEmpty()
        if (profile !in known) {
            store.edit { putStringSet(KEY_PROFILES, known + profile) }
        }
    }

    private fun ask(app: Context, profile: String) {
        if (!registered) {
            synchronized(this) {
                if (!registered) {
                    ContextCompat.registerReceiver(
                        app,
                        receiver,
                        IntentFilter(ACTION_REPLY),
                        ContextCompat.RECEIVER_EXPORTED,
                    )
                    registered = true
                }
            }
        }
        // Opening a tab also brings the app to the foreground, which asks as well.
        val now = android.os.SystemClock.elapsedRealtime()
        val last = askedAt.put(profile, now)
        if (last != null && now - last < ASK_AGAIN_AFTER_MS) {
            return
        }
        val id = UUID.randomUUID().toString()
        asked[id] = profile
        val query = Intent(ACTION_QUERY)
            .setComponent(ComponentName(KOJIKI_PACKAGE, KOJIKI_RECEIVER))
            .putExtra("wg", profile)
            .putExtra("reply_package", app.packageName)
            .putExtra("reply_action", ACTION_REPLY)
            .putExtra("request_id", id)
        try {
            app.sendBroadcast(query)
        } catch (e: SecurityException) {
            asked.remove(id)
            Log.e(TAG, "cannot ask kojiki for $profile", e)
        }
    }

    @OptIn(ExperimentalAndroidComponentsApi::class)
    private fun hand(context: Context, profile: String, config: JSONObject) {
        val key = profile.toByteArray().joinToString("") { "%02x".format(it) }
        context.components.core.engine.setBrowserPref(
            PREF_BRANCH + key,
            config.toString(),
            Branch.DEFAULT,
            onSuccess = {},
            onError = { Log.e(TAG, "the engine did not take the proxy of $profile", it) },
        )
    }
}
