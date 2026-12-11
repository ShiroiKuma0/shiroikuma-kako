/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.app.Activity
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import android.widget.TextView
import android.widget.Toast
import org.mozilla.fenix.R

/**
 * 白い熊 火狐 UI: the two brief messages the platform draws in colours no theme reaches — a toast
 * and the hint a long press shows — as framed panels in roles of their own.
 *
 * A toast is made by the platform call and then given a view; the platform shows such a view
 * only while the app is in front, so with no activity started the toast stays as the system
 * draws it. The long-press hint is taken off every view that carries one and shown as a small
 * popup instead; a view with a long-press action of its own shows no hint, as before.
 */
object KakoHints {

    @Volatile
    private var started = 0

    /** An activity came to the front, or left it. */
    fun onStarted(delta: Int) {
        started = (started + delta).coerceAtLeast(0)
    }

    /** Dresses [toast], which shows [text], in the toast roles. */
    @Suppress("DEPRECATION") // A toast with a view is the only way to draw one ourselves.
    fun dress(context: Context, toast: Toast, text: CharSequence) {
        if (started == 0 || !KakoTheme.isEnabled(context)) return
        toast.view =
            panel(context, text, KakoSlot.TOAST_BACKGROUND, KakoSlot.TOAST_BORDER, KakoSlot.TOAST_TEXT)
    }

    /** A toast in the toast roles, for the fork's own messages. */
    fun toast(context: Context, text: CharSequence, long: Boolean = false) {
        val toast = Toast.makeText(context, text, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT)
        dress(context, toast, text)
        toast.show()
    }

    /**
     * Watches the window of [activity]: after each layout pass every view that carries a
     * long-press hint hands it over. From Android 11 only — below it a view cannot say whether
     * it has a long-press action of its own, and the platform's hint stays.
     */
    fun watch(activity: Activity) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val decor = activity.window?.decorView ?: return
        // An activity that is recreated hands its window, and with it this very view, to its
        // successor. So the view is watched once, and the listener holds no activity: one
        // listener per activity kept every earlier activity in memory, and walked the views
        // once per earlier activity after each layout pass (白い熊, 2026-12-11).
        synchronized(watched) {
            if (watched.put(decor, true) != null) return
        }
        val app = activity.applicationContext
        decor.viewTreeObserver.addOnGlobalLayoutListener {
            if (KakoTheme.isEnabled(app)) takeHints(decor)
        }
    }

    private val watched = java.util.WeakHashMap<View, Boolean>()

    private fun takeHints(view: View) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val hint = view.tooltipText
        if (!hint.isNullOrEmpty()) {
            view.tooltipText = null
            view.setTag(R.id.kako_hint, hint)
            // A view with a long-press action of its own keeps it and shows no hint.
            if (!view.hasOnLongClickListeners()) {
                view.setOnLongClickListener { anchor ->
                    (anchor.getTag(R.id.kako_hint) as? CharSequence)?.let { show(anchor, it) }
                    true
                }
            }
        }
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) takeHints(view.getChildAt(index))
        }
    }

    private fun show(anchor: View, text: CharSequence) {
        val context = anchor.context
        val content =
            panel(context, text, KakoSlot.TOOLTIP_GROUND, KakoSlot.TOOLTIP_FRAME, KakoSlot.TOOLTIP_TEXT)
        val popup =
            PopupWindow(content, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                isOutsideTouchable = true
                isFocusable = false
            }
        try {
            popup.showAsDropDown(anchor, 0, context.kakoDp(HINT_GAP_DP), Gravity.CENTER_HORIZONTAL)
        } catch (_: RuntimeException) {
            // The anchor left its window between the press and now.
            return
        }
        anchor.postDelayed({ if (popup.isShowing) popup.dismiss() }, HINT_MILLIS)
    }

    private fun panel(context: Context, text: CharSequence, ground: KakoSlot, frame: KakoSlot, ink: KakoSlot): TextView =
        TextView(context).apply {
            this.text = text
            setTextColor(KakoTheme.color(context, ink))
            textSize = TEXT_SIZE_SP
            maxWidth = context.kakoDp(MAX_WIDTH_DP)
            val side = context.kakoDp(PAD_SIDE_DP)
            val edge = context.kakoDp(PAD_EDGE_DP)
            setPadding(side, edge, side, edge)
            background = GradientDrawable().apply {
                cornerRadius = context.kakoDp(RADIUS_DP).toFloat()
                setColor(KakoTheme.color(context, ground))
                setStroke(context.kakoDp(KakoTheme.PILL_THIN_DP), KakoTheme.color(context, frame))
            }
        }

    private const val TEXT_SIZE_SP = 14f
    private const val MAX_WIDTH_DP = 320f
    private const val PAD_SIDE_DP = 16f
    private const val PAD_EDGE_DP = 10f
    private const val RADIUS_DP = 12f
    private const val HINT_GAP_DP = 4f
    private const val HINT_MILLIS = 1800L
}
