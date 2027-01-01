/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.app.KeyguardManager
import android.content.Intent
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.mozilla.fenix.HomeActivity
import org.mozilla.fenix.R
import org.mozilla.fenix.customtabs.ExternalAppBrowserActivity

/**
 * Asks for the access to all files at every start by hand, as long as it is not granted (白い熊,
 * 2026-12-31, for all apps; the theme's "All files access is requested at the start"). It waits for the
 * first-run pages and for any other window, and never comes over what another app has sent here.
 * "Not now" holds until the next start; Android's picker is the fallback.
 */
object KakoFileAccess {
    private const val LOOK_MS = 500L

    // Of this start of the app, not of one activity: a change of the browsing mode makes a new one.
    private var asked = false

    // Another app has sent something here; until the app is left, it is not asked.
    private var sent = false

    /** To be called when [activity] is made; [fresh]: not made again from a saved state. */
    fun watch(activity: HomeActivity, fresh: Boolean, controller: () -> NavController) {
        if (activity is ExternalAppBrowserActivity || !KakoFiles.askable) return
        if (fresh) asked = false
        arrived(activity.intent)
        var dialog: AlertDialog? = null
        activity.lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onResume(owner: LifecycleOwner) {
                    if (dialog?.isShowing == true && KakoFiles.allowed) dialog?.dismiss()
                }

                override fun onPause(owner: LifecycleOwner) {
                    sent = false
                }

                override fun onDestroy(owner: LifecycleOwner) {
                    // Made anew under the open question: it is asked again.
                    if (dialog?.isShowing == true) {
                        asked = false
                        dialog?.dismiss()
                    }
                }
            },
        )
        activity.lifecycleScope.launch {
            activity.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var calm = false
                while (!asked && !sent && !KakoFiles.allowed) {
                    delay(LOOK_MS)
                    val free = isFree(activity, controller())
                    // Seen free twice: the first page may still be giving way to another window.
                    if (free && calm) {
                        asked = true
                        dialog = ask(activity)
                    }
                    calm = free
                }
            }
        }
    }

    /** To be called for what comes to the open app. */
    fun arrived(intent: Intent?) {
        sent = intent?.action != Intent.ACTION_MAIN
    }

    private fun isFree(activity: HomeActivity, controller: NavController): Boolean {
        val page = controller.currentDestination?.id
        return page != null && page != R.id.startupFragment && page != R.id.onboardingFragment &&
            activity.window.decorView.hasWindowFocus() &&
            activity.getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != true
    }

    private fun ask(activity: HomeActivity): AlertDialog =
        AlertDialog.Builder(activity)
            .setTitle(R.string.kako_files_access)
            .setMessage(R.string.kako_files_access_ask)
            .setPositiveButton(R.string.kako_files_access_yes) { _, _ -> KakoFiles.openSettings(activity) }
            .setNegativeButton(R.string.kako_files_access_later, null)
            .create()
            .applyKakoBorder()
            .apply { show() }
}
