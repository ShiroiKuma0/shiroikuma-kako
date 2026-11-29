/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package mozilla.components.support.ktx.android.view

import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes

/**
 * Fork (白い熊 火狐): a drop-in for `Toast.makeText`, so that a toast can take the fork's look. A
 * call site changes `Toast.makeText(` into `ForkToast.makeText(` and nothing else
 * (`tools/kako/apply_toasts.py` does that again after an upstream adoption). The toast is made
 * by the platform call and then handed to [ForkViewStyle.toast], which Fenix sets.
 */
object ForkToast {
    /** As [Toast.makeText]. */
    fun makeText(context: Context?, text: CharSequence, duration: Int): Toast =
        Toast.makeText(context, text, duration).also { toast ->
            if (context != null) ForkViewStyle.toast?.invoke(context, toast, text)
        }

    /** As [Toast.makeText]. */
    fun makeText(context: Context?, @StringRes resId: Int, duration: Int): Toast =
        if (context == null) Toast.makeText(null, resId, duration) else makeText(context, context.resources.getText(resId), duration)
}
