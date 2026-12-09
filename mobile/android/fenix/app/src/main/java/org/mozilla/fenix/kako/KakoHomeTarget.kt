/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import androidx.navigation.NavController
import mozilla.components.browser.state.search.SearchEngine
import mozilla.components.browser.state.state.selectedOrDefaultSearchEngine
import mozilla.components.feature.search.ext.buildSearchUrl
import mozilla.components.support.ktx.kotlin.isUrl
import mozilla.components.support.ktx.kotlin.toNormalizedUrl
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import mozilla.components.compose.base.button.FilledButton
import mozilla.components.compose.base.button.OutlinedButton
import org.mozilla.fenix.BrowserDirection
import org.mozilla.fenix.HomeActivity
import org.mozilla.fenix.R
import org.mozilla.fenix.browser.browsingmode.BrowsingMode
import org.mozilla.fenix.ext.components
import org.mozilla.fenix.home.ui.horizontalMargin

/**
 * The kind of tab the home page opens its links in (白い熊, 2026-12-07): the four pages of the tab manager.
 *
 * @property private Whether the tab is a private one.
 * @property wg Whether the tab is bound to a WireGuard profile.
 * @property profile The profile's name; only read when [wg] is set.
 */
internal data class KakoHomeTarget(
    val private: Boolean = false,
    val wg: Boolean = false,
    val profile: String = "",
) {
    /** An ordinary tab: what upstream's own handlers open, so those are left to do it. */
    val isRegular: Boolean
        get() = !private && !wg

    /** The session context of a tab of this kind, null for a tab outside every tunnel. */
    val contextId: String?
        get() = if (wg) KakoWgTabs.contextId(profile) else null

    /**
     * Whether a tab of this kind can be opened; says why not when it cannot.
     */
    fun ready(context: Context): Boolean {
        if (wg && profile.isEmpty()) {
            KakoHints.toast(context, context.getString(R.string.kako_wg_empty_no_profile), long = true)
            return false
        }
        return true
    }

    /** Opens [url] in a new, selected tab of this kind and shows it. */
    fun open(context: Context, url: String) {
        if (!ready(context)) return
        val activity = context.homeActivity()
        activity?.browsingModeManager?.mode = BrowsingMode.fromBoolean(private)
        if (wg) {
            KakoWgTabs.open(context, url, profile, private)
        } else {
            context.components.useCases.tabsUseCases.addTab(url = url, selectTab = true, private = private)
        }
        activity?.openToBrowser(BrowserDirection.FromHome)
    }

    /**
     * Opens every one of [pages] (address to title) in a tab of this kind, behind the current one. The tabs are not
     * loaded until they are looked at.
     */
    fun openAll(context: Context, pages: List<Pair<String, String>>) {
        if (!ready(context)) return
        if (wg) KakoWgTabs.prepare(context, profile)
        val addTab = context.components.useCases.tabsUseCases.addTab
        pages.forEach { (url, title) ->
            addTab(
                url = url,
                selectTab = false,
                startLoading = false,
                contextId = contextId,
                title = title,
                private = private,
            )
        }
        KakoHints.toast(context, context.getString(R.string.kako_home_history_opened, pages.size))
    }
}

/**
 * The kind of tab chosen on the home page now. It is held here, not in the page, because an address typed into the
 * home page's address bar is opened by the toolbar's middleware, which must open that kind of tab too — on
 * 161.0.1+011 it opened an ordinary tab outside every tunnel, whatever was chosen.
 */
internal object KakoHomeTargets {
    var current by mutableStateOf(KakoHomeTarget())

    // Until when a kind set by [show] outlives the home page's own return to an ordinary tab.
    private var shownUntil = 0L
    private const val SHOWN_FOR_MS = 3000L

    /**
     * Chooses [target] for the home page that is about to be shown — by the "+" of a page of the tab manager, which
     * opens the home page with that page's kind chosen.
     */
    fun show(target: KakoHomeTarget) {
        current = target
        shownUntil = android.os.SystemClock.elapsedRealtime() + SHOWN_FOR_MS
    }

    /**
     * Chooses an ordinary or a private tab for the home page that the "+" of a line of the tab strip is about to
     * open. The home page is the ordinary one, in the normal browsing mode, as for the tab manager's "+". Where
     * the home page is a tab of its own, upstream's way stays.
     */
    fun showFor(context: Context, private: Boolean) {
        if (context.components.settings.enableHomepageAsNewTab) return
        show(KakoHomeTarget(private = private))
        context.homeActivity()?.browsingModeManager?.mode = BrowsingMode.Normal
    }

    /**
     * Called when the home page is put together: back to an ordinary tab, unless a kind was chosen for this very
     * showing. The page may be put together more than once on its way (a change of the browsing mode builds the
     * screen again), which is why the choice holds for a moment and not for one call.
     */
    fun onHomeShown() {
        if (android.os.SystemClock.elapsedRealtime() > shownUntil) {
            current = KakoHomeTarget()
        }
    }

    /**
     * Opens [text] — an address, or words to search for — in the kind of tab chosen on the home page, when the home
     * page is where the user is and another kind than an ordinary tab is chosen. Every way of opening a page from
     * the home page that is not one of its own rows asks here first: typing, the scanner, the clipboard.
     *
     * @param searchEngine The engine to search with; the default one when null.
     * @param forceSearch Whether [text] is searched for even when it reads as an address.
     * @return Whether the page was opened here; false leaves it to upstream's own handling.
     */
    fun openFromHome(
        context: Context,
        navController: NavController,
        text: String,
        searchEngine: SearchEngine? = null,
        forceSearch: Boolean = false,
    ): Boolean {
        val target = current
        if (target.isRegular || navController.currentDestination?.id != R.id.homeFragment) return false
        val engine = searchEngine ?: context.components.core.store.state.search.selectedOrDefaultSearchEngine
        val url =
            if (!forceSearch && text.isUrl()) {
                text.toNormalizedUrl()
            } else {
                engine?.buildSearchUrl(text) ?: text
            }
        target.open(context, url)
        return true
    }
}

private fun Context.homeActivity(): HomeActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is HomeActivity) return current
        current = current.baseContext
    }
    return null
}

/**
 * The selector at the top of the home page: one pill per kind of tab, in the order of the tab manager's pages, and
 * under them — while a WireGuard kind is chosen — one pill per profile kojiki lists, the default first.
 *
 * @param target The kind chosen now.
 * @param onChange Invoked with the kind a tap chose.
 */
@Composable
internal fun KakoHomeTargetBar(
    target: KakoHomeTarget,
    onChange: (KakoHomeTarget) -> Unit,
) {
    val context = LocalContext.current
    val default = remember { KakoWgTabs.profile(context) }

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        PillRow {
            val kinds =
                listOf(
                    Triple(true, false, R.string.kako_home_target_private),
                    Triple(true, true, R.string.kako_home_target_private_wg),
                    Triple(false, false, R.string.kako_home_target_normal),
                    Triple(false, true, R.string.kako_home_target_wg),
                )
            kinds.forEach { (private, wg, label) ->
                Pill(
                    text = stringResource(label),
                    selected = target.private == private && target.wg == wg,
                    onClick = {
                        onChange(
                            target.copy(
                                private = private,
                                wg = wg,
                                profile = target.profile.ifEmpty { default },
                            )
                        )
                    },
                )
            }
        }

        if (target.wg) {
            // kojiki may hold a hundred profiles: the row shows the default, the ones used last
            // and the one chosen, and its last pill opens the whole tree.
            val names =
                remember(target.profile) {
                    (listOf(default) + KakoWgTabs.recent(context) + target.profile)
                        .filter { it.isNotEmpty() }
                        .distinct()
                }

            Spacer(modifier = Modifier.height(8.dp))

            PillRow {
                names.forEach { name ->
                    Pill(
                        text = name,
                        selected = target.profile == name,
                        onClick = { onChange(target.copy(profile = name)) },
                    )
                }
                Pill(
                    text = stringResource(R.string.kako_wg_pick_other) + " ›",
                    selected = false,
                    onClick = {
                        KakoWgPicker.pick(
                            context = context,
                            title = R.string.kako_wg_pick_title_new,
                            current = target.profile,
                            withNone = false,
                        ) { profile -> if (profile != null) onChange(target.copy(profile = profile.name)) }
                    },
                )
            }
        }
    }
}

@Composable
private fun PillRow(content: @Composable () -> Unit) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = horizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        content()
    }
}

/** The chosen pill is the main one of its row — thick frame, bold label; the others are regular. */
@Composable
private fun Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    if (selected) {
        FilledButton(text = text, onClick = onClick)
    } else {
        OutlinedButton(text = text, onClick = onClick)
    }
}
