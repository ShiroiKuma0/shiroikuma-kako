/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.support.ktx.android.content

import android.content.Context
import android.content.Intent

/**
 * Fork (白い熊 火狐): the one way by which android-components share something, so that the app can show
 * its own dialog in the place of the system's sheet.
 */
object ForkShare {
    /** Shows the app's own dialog for an `ACTION_SEND`. Set by Fenix. */
    @Volatile
    var own: ((Context, Intent) -> Unit)? = null

    /** Opens the app's own dialog for [send]; false where there is none, and the caller opens the system's sheet. */
    fun show(context: Context, send: Intent): Boolean {
        own?.invoke(context, send) ?: return false
        return true
    }
}
