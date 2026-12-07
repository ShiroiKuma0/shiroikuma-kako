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
    private const val ACTION_PROFILES = "com.celzero.bravedns.intent.action.KOJIKI_WG_PROFILES"
    private const val OP_PROFILES = "wg_profiles"
    private const val LIST_WAIT_MS = 2500L

    /** One WireGuard profile of kojiki on whose app list this app stands. */
    data class Profile(val id: Int, val name: String, val on: Boolean, val proxy: String)

    /** request id -> who waits for the list of profiles. */
    private val listAsked = ConcurrentHashMap<String, (List<Profile>?) -> Unit>()

    // Names only — never anything the answer contained.
    private const val STORE = "kako_wg_tabs"
    private const val KEY_PROFILES = "profiles"
    private const val KEY_PROFILE = "profile"
    private const val KEY_PROFILE_ID = "profile_id"

    // name -> kojiki's id, as a JSON object; learned from every list of profiles kojiki sends.
    private const val KEY_IDS = "profile_ids"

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
            listAsked.remove(text("request_id"))?.let { waiting ->
                val list =
                    if (text("op") == OP_PROFILES && text("ok").toBoolean()) parseProfiles(text("profiles")) else null
                if (list != null) reconcile(context, list)
                waiting(list)
                return
            }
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

    /** The profile a tab of that context is bound to, or null for an ordinary tab. */
    fun profileOf(contextId: String?): String? =
        contextId?.takeIf { it.startsWith(CONTEXT_PREFIX) }?.removePrefix(CONTEXT_PREFIX)?.takeIf { it.isNotEmpty() }

    /**
     * The profile picked for the one tab that is opened next from a WireGuard page of the tab
     * manager (a long press on its "+"); taken once, after which the default counts again.
     */
    @Volatile
    private var nextProfile: String? = null

    fun setNextProfile(profile: String) {
        nextProfile = profile
    }

    /** The profile for a tab opened now: the one just picked, else the default of the settings. */
    fun takeProfile(context: Context): String {
        val picked = nextProfile
        nextProfile = null
        return picked ?: profile(context)
    }

    /**
     * Moves the tab [tabId] to the WireGuard profile [profile], or out of every tunnel when it
     * is null.
     *
     * A tab's session context cannot be changed once the tab exists, so the tab is replaced: a
     * new one, bound to the new profile, takes its place and loads the same address, and the
     * old one is closed. The new tab is in the new profile's own cookie jar — nothing the page
     * stored travels from one tunnel to another, and so a site cannot tie the two together.
     *
     * What does travel is the tab's own: its back and forward history, its scroll position and
     * what was typed into the page ([carriedState]). The page is fetched again, through the new
     * tunnel.
     */
    fun move(context: Context, tabId: String, profile: String?) {
        val app = context.applicationContext
        val store = app.components.core.store
        val tab = store.state.tabs.firstOrNull { it.id == tabId } ?: return
        if (profile == profileOf(tab.contextId)) return
        if (profile != null) {
            remember(app, profile)
            ask(app, profile)
        }
        val wasSelected = store.state.selectedTabId == tabId
        // As in open(): the tab exists at once, and its channels wait in the engine for kojiki's
        // answer; nothing of it can leave before that.
        // A tab with a state is restored from it when its engine session is made, exactly as a
        // tab is after a restart of the app; one without is loaded from its address.
        val newTab = mozilla.components.browser.state.state.createTab(
            url = tab.content.url.ifEmpty { "about:blank" },
            private = tab.content.private,
            contextId = profile?.let { contextId(it) },
            title = tab.content.title,
            desktopMode = tab.content.desktopMode,
            lastAccess = tab.lastAccess,
            engineSessionState = carriedState(app, tab.engineState.engineSessionState),
        )
        val newId = newTab.id
        store.dispatch(
            mozilla.components.browser.state.action.TabListAction.AddTabAction(newTab, select = wasSelected),
        )
        // Where the old tab stood.
        store.dispatch(
            mozilla.components.browser.state.action.TabListAction.MoveTabsAction(listOf(newId), tabId, true),
        )
        app.components.useCases.tabsUseCases.removeTab(tabId)
    }

    /**
     * The session state of a tab, made fit for a tab of another context: history, scroll
     * positions and form contents stay; every principal an entry holds goes.
     *
     * An entry of the session history carries serialized principals, and a principal carries
     * the session context it was made in. `principalToInherit` is the one that matters: a
     * document that inherits its principal (about:blank, srcdoc) would be in the OLD context
     * inside the new tab, and what it then fetches would go where the old context goes — direct,
     * for a tab that has just been moved INTO a tunnel. So none of them is carried. Without a
     * triggering principal Gecko restores an entry with a null principal, which every web
     * address accepts; the system principal carries no context and is kept.
     *
     * Null — and the tab is then loaded from its address alone — when there is no state or it
     * cannot be read.
     */
    private fun carriedState(
        app: Context,
        state: mozilla.components.concept.engine.EngineSessionState?,
    ): mozilla.components.concept.engine.EngineSessionState? {
        state ?: return null
        return try {
            val out = java.io.StringWriter()
            state.writeTo(android.util.JsonWriter(out))
            val wrapper = JSONObject(out.toString())
            val gecko = JSONObject(wrapper.getString(STATE_KEY))
            stripPrincipals(gecko)
            wrapper.put(STATE_KEY, gecko.toString())
            app.components.core.engine.createSessionState(wrapper)
        } catch (e: org.json.JSONException) {
            Log.e(TAG, "the tab's state is not carried", e)
            null
        } catch (e: java.io.IOException) {
            Log.e(TAG, "the tab's state is not carried", e)
            null
        }
    }

    private const val STATE_KEY = "GECKO_STATE"
    private val CONTEXT_BOUND_KEYS =
        listOf("principalToInherit_base64", "partitionedPrincipalToInherit_base64", "policyContainer", "csp")
    private const val TRIGGERING_KEY = "triggeringPrincipal_base64"

    private fun stripPrincipals(node: Any?) {
        when (node) {
            is JSONObject -> {
                CONTEXT_BOUND_KEYS.forEach { node.remove(it) }
                if (node.has(TRIGGERING_KEY) && !isSystemPrincipal(node.optString(TRIGGERING_KEY))) {
                    node.remove(TRIGGERING_KEY)
                }
                node.keys().asSequence().toList().forEach { stripPrincipals(node.opt(it)) }
            }
            is org.json.JSONArray -> (0 until node.length()).forEach { stripPrincipals(node.opt(it)) }
        }
    }

    /** A serialized principal is JSON, keyed by its kind, in Base64 — once or twice over. */
    private fun isSystemPrincipal(serialized: String): Boolean {
        var text = serialized
        repeat(2) {
            if (text.startsWith("{")) return@repeat
            text = try {
                String(Base64.decode(text, Base64.DEFAULT))
            } catch (e: IllegalArgumentException) {
                return false
            }
        }
        // Kind 3 is the system principal (BasePrincipal::PrincipalKind); it has no context.
        return text.startsWith("{\"3\"") && !text.contains("geckoViewSessionContextId")
    }

    /** Whether a tab of that context is a WireGuard tab. */
    fun isWg(contextId: String?): Boolean = contextId?.startsWith(CONTEXT_PREFIX) == true

    /**
     * The profile the WireGuard pages of the tab manager open their tabs with — set once in the
     * UI settings — or the empty string.
     */
    fun profile(context: Context): String =
        context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getString(KEY_PROFILE, "").orEmpty()

    /**
     * @param id kojiki's id of the profile when it was picked from kojiki's list; a name typed
     *   by hand has none. The id outlives a renaming of the profile, the name does not.
     */
    fun setProfile(context: Context, profile: String, id: Int? = null) {
        val app = context.applicationContext
        val name = profile.trim()
        app.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit {
            putString(KEY_PROFILE, name)
            if (id != null) putInt(KEY_PROFILE_ID, id) else remove(KEY_PROFILE_ID)
        }
        if (name.isNotEmpty()) {
            // Asked at once, so that a wrong name or a missing entry on kojiki's list shows now.
            remember(app, name)
            ask(app, name)
        }
    }

    /** The session context id of a tab bound to [profile]. */
    fun contextId(profile: String): String = CONTEXT_PREFIX + profile

    /**
     * Asks kojiki which profiles this app may use. [onResult] is called once, on the main
     * thread: with the list (empty when this app is on no profile's list), or with null when no
     * answer came — a kojiki that does not know the question, or none installed.
     */
    fun listProfiles(context: Context, onResult: (List<Profile>?) -> Unit) {
        val app = context.applicationContext
        register(app)
        val id = UUID.randomUUID().toString()
        val main = android.os.Handler(android.os.Looper.getMainLooper())
        listAsked[id] = { list -> main.post { onResult(list) } }
        val query = Intent(ACTION_PROFILES)
            .setComponent(ComponentName(KOJIKI_PACKAGE, KOJIKI_RECEIVER))
            .putExtra("reply_package", app.packageName)
            .putExtra("reply_action", ACTION_REPLY)
            .putExtra("request_id", id)
        try {
            app.sendBroadcast(query)
        } catch (e: SecurityException) {
            Log.e(TAG, "cannot ask kojiki for its profiles", e)
        }
        main.postDelayed({ listAsked.remove(id)?.invoke(null) }, LIST_WAIT_MS)
    }

    private fun parseProfiles(json: String): List<Profile>? =
        try {
            val array = org.json.JSONArray(json)
            (0 until array.length()).mapNotNull { index ->
                val entry = array.optJSONObject(index) ?: return@mapNotNull null
                val name = entry.optString("name")
                if (name.isEmpty()) return@mapNotNull null
                Profile(
                    id = entry.optInt("id", -1),
                    name = name,
                    on = entry.optBoolean("on", false),
                    proxy = entry.optString("proxy"),
                )
            }
        } catch (e: org.json.JSONException) {
            Log.e(TAG, "kojiki's list of profiles is not readable", e)
            null
        }

    /**
     * kojiki's id of the profile [name], or null when no list of kojiki's has named it. A name
     * is not unique in kojiki — an import can bring a profile of the same name a second time —
     * and asked by name kojiki may pick one this app is not allowed on. So kojiki is asked by
     * id whenever one is known.
     */
    private fun idOf(app: Context, name: String): Int? =
        try {
            val ids = app.getSharedPreferences(STORE, Context.MODE_PRIVATE).getString(KEY_IDS, null)
            ids?.let { JSONObject(it).optInt(name, -1) }?.takeIf { it >= 0 }
        } catch (e: org.json.JSONException) {
            null
        }

    /**
     * Keeps the id of every name of [list], which holds only profiles this app may use. Of two
     * allowed profiles with one name, the one whose proxy is up counts, then the one switched
     * on, then the first.
     */
    private fun learnIds(app: Context, list: List<Profile>) {
        val ids = JSONObject()
        list.filter { it.id >= 0 }
            .groupBy { it.name }
            .forEach { (name, same) ->
                val pick = same.firstOrNull { it.proxy == "up" } ?: same.firstOrNull { it.on } ?: same.first()
                ids.put(name, pick.id)
            }
        app.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit { putString(KEY_IDS, ids.toString()) }
    }

    /** A profile renamed in kojiki keeps its id: the stored name follows it. */
    private fun reconcile(context: Context, list: List<Profile>) {
        learnIds(context.applicationContext, list)
        val store = context.applicationContext.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        val id = store.getInt(KEY_PROFILE_ID, -1)
        if (id < 0) return
        val now = list.firstOrNull { it.id == id } ?: return
        if (now.name != store.getString(KEY_PROFILE, "")) {
            setProfile(context, now.name, now.id)
        }
    }

    /**
     * A fetch client for what the app fetches on behalf of the selected tab while the user
     * types — search suggestions above all. When that tab is a WireGuard tab the request carries
     * its context and goes through its tunnel, like the page itself.
     */
    fun clientForSelectedTab(
        client: mozilla.components.concept.fetch.Client,
        store: mozilla.components.browser.state.store.BrowserStore,
    ): mozilla.components.concept.fetch.Client =
        object : mozilla.components.concept.fetch.Client() {
            override fun fetch(
                request: mozilla.components.concept.fetch.Request,
            ): mozilla.components.concept.fetch.Response {
                val state = store.state
                val contextId = state.tabs.firstOrNull { it.id == state.selectedTabId }?.contextId
                if (request.contextId == null && isWg(contextId)) {
                    request.contextId = contextId
                }
                return client.fetch(request)
            }
        }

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

    /** Remembers [profile] and asks for its proxy, for tabs that are opened by other means than [open]. */
    fun prepare(context: Context, profile: String) {
        val app = context.applicationContext
        remember(app, profile)
        ask(app, profile)
    }

    /** Asks for every profile a tab was ever opened with. Called at start and on each return. */
    fun askAll(context: Context) {
        val app = context.applicationContext
        // The list first: it brings the ids to ask by, and tells whether the chosen profile was
        // renamed meanwhile. With no answer — an older kojiki — the names are asked for.
        listProfiles(app) {
            app.getSharedPreferences(STORE, Context.MODE_PRIVATE)
                .getStringSet(KEY_PROFILES, emptySet())
                .orEmpty()
                .forEach { ask(app, it) }
        }
    }

    private fun remember(app: Context, profile: String) {
        val store = app.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        val known = store.getStringSet(KEY_PROFILES, emptySet()).orEmpty()
        if (profile !in known) {
            store.edit { putStringSet(KEY_PROFILES, known + profile) }
        }
    }

    private fun register(app: Context) {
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
    }

    private fun ask(app: Context, profile: String) {
        register(app)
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
            // By id when kojiki has told one: a name is not unique there.
            .putExtra("wg", idOf(app, profile)?.toString() ?: profile)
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
