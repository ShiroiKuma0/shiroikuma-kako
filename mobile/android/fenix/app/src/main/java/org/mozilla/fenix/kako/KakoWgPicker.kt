/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.Context
import androidx.appcompat.app.AlertDialog
import mozilla.components.browser.state.selector.selectedTab
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.components

/**
 * The choice of a WireGuard profile for one tab: for a tab that is about to be opened, and for
 * a tab that is open — which then moves to the profile picked, or out of every tunnel
 * ([KakoWgTabs.move]).
 *
 * The list is kojiki's: the profiles on whose app list this app stands, with their state. The
 * default profile of the UI settings stands first.
 */
object KakoWgPicker {
    /**
     * Asks which profile the next tab of a WireGuard page is opened with. [onPicked] is not
     * called when the dialog is left without a choice.
     */
    fun forNewTab(context: Context, onPicked: (String) -> Unit) {
        choose(
            context = context,
            title = R.string.kako_wg_pick_title_new,
            current = KakoWgTabs.profile(context),
            withNone = false,
        ) { profile -> if (profile != null) onPicked(profile) }
    }

    /**
     * Asks which tunnel the tab [tabId] — the selected tab when null — goes through from now
     * on, and moves it there. Going into a tunnel, or from one to another, asks nothing more;
     * leaving every tunnel is confirmed, because the same page then loads over the direct line.
     */
    fun forTab(context: Context, tabId: String? = null) {
        val store = context.components.core.store
        val tab =
            (if (tabId != null) store.state.tabs.firstOrNull { it.id == tabId } else store.state.selectedTab)
                ?: return
        val current = KakoWgTabs.profileOf(tab.contextId)
        choose(
            context = context,
            title = R.string.kako_wg_pick_title_tab,
            current = current,
            withNone = true,
        ) { profile ->
            when {
                profile == current -> Unit
                profile == null -> confirmLeaving(context) {
                    KakoWgTabs.move(context, tab.id, null)
                    KakoHints.toast(context, context.getString(R.string.kako_wg_left))
                }
                else -> {
                    KakoWgTabs.move(context, tab.id, profile)
                    KakoHints.toast(context, context.getString(R.string.kako_wg_moved, profile))
                }
            }
        }
    }

    private fun confirmLeaving(context: Context, onConfirmed: () -> Unit) {
        AlertDialog.Builder(context)
            .setTitle(R.string.kako_wg_leave_title)
            .setMessage(R.string.kako_wg_leave_message)
            .setPositiveButton(R.string.kako_wg_leave_confirm) { _, _ -> onConfirmed() }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
            .applyKakoBorder()
            .show()
    }

    /**
     * @param current the profile marked as chosen; null marks "no tunnel" when that row exists.
     * @param withNone whether "No tunnel" is offered, as the last row.
     * @param onPicked called with the profile's name, or with null for "No tunnel".
     */
    private fun choose(
        context: Context,
        title: Int,
        current: String?,
        withNone: Boolean,
        onPicked: (String?) -> Unit,
    ) {
        KakoWgTabs.listProfiles(context) { answer ->
            val default = KakoWgTabs.profile(context)
            // An older kojiki does not know the question: the default of the settings, and the
            // profile the tab is on, are then all there is to offer.
            val profiles =
                answer ?: listOfNotNull(default.takeIf { it.isNotEmpty() }, current?.takeIf { it.isNotEmpty() })
                    .distinct()
                    .map { KakoWgTabs.Profile(id = -1, name = it, on = true, proxy = "") }
            if (profiles.isEmpty()) {
                val message = if (answer == null) R.string.kako_wg_no_answer else R.string.kako_wg_profile_no_list
                runCatching {
                    AlertDialog.Builder(context)
                        .setTitle(title)
                        .setMessage(message)
                        .setPositiveButton(android.R.string.ok, null)
                        .create()
                        .applyKakoBorder()
                        .show()
                }
                return@listProfiles
            }
            val ordered = profiles.sortedByDescending { it.name == default }
            val labels =
                ordered.map {
                    val state = context.getString(if (it.on) R.string.kako_wg_profile_on else R.string.kako_wg_profile_off)
                    when {
                        answer == null -> it.name
                        it.name == default -> context.getString(R.string.kako_wg_pick_entry_default, it.name, state)
                        else -> context.getString(R.string.kako_wg_pick_entry, it.name, state)
                    }
                }.toMutableList()
            if (withNone) labels += context.getString(R.string.kako_wg_pick_none)
            val checked =
                when {
                    current != null -> ordered.indexOfFirst { it.name == current }
                    withNone -> labels.lastIndex
                    else -> -1
                }
            // The answer comes a moment after the tap; the screen it was asked from may be gone.
            runCatching {
                AlertDialog.Builder(context)
                    .setTitle(title)
                    .setSingleChoiceItems(labels.toTypedArray(), checked) { dialog, which ->
                        dialog.dismiss()
                        onPicked(ordered.getOrNull(which)?.name)
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .create()
                    .applyKakoBorder()
                    .show()
            }
        }
    }
}
