/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.support.ktx.android.content

import android.content.Context
import android.content.Intent

/**
 * Fork (白い熊 火狐): the one way by which android-components open a picker of files, so that the app
 * can show its own dialog in its place. A call site builds upstream's intent and hands it to
 * [redirect]; the answer has the same form whichever of the two was shown.
 */
object ForkFilePicker {
    /** What the file or directory is for. */
    enum class Purpose { PAGE_FILE, PAGE_DIRECTORY, EXTENSION, BOOKMARKS }

    /** The app's own dialog for an intent that asks for a picker, or null where it cannot be shown. Set by Fenix. */
    @Volatile
    var own: ((Context, Intent, Purpose) -> Intent?)? = null

    /** The app's own dialog where it can be shown, else [intent] itself. */
    fun redirect(context: Context, intent: Intent, purpose: Purpose): Intent = own?.invoke(context, intent, purpose) ?: intent
}
