/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.annotation.SuppressLint
import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.navigation.NavController
import androidx.navigation.findNavController
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.state.BrowserState
import org.mozilla.fenix.R
import org.mozilla.fenix.ext.asActivity
import org.mozilla.fenix.ext.components

/**
 * Where the zoom of a site ([KakoSiteZoom]) is set: a bar at the bottom of the screen, under which
 * the page changes and can be scrolled, and the list of all sites that have one.
 */
object KakoZoomBar {
    /** Shows the bar for the site the tab [tabId] is at. It follows the tab to another site. */
    fun show(context: Context, tabId: String) {
        val activity = context.asActivity() ?: return
        val store = activity.components.core.store

        fun page(state: BrowserState): Pair<String, Boolean>? {
            val tab = state.selectedTab?.takeIf { it.id == tabId } ?: return null
            return KakoSiteZoom.hostOf(tab.content.url)?.let { it to tab.content.private }
        }

        var shown = page(store.state) ?: return
        val dialog = Dialog(activity)
        val name = note(activity, KakoSiteZoom.readable(shown.first))
        fun percent() = KakoSiteZoom.percent(shown.first, shown.second)
        // What the page was last loaded with. It is loaded again when the value comes to rest at
        // another one, for pages whose scripts measure only while they load (白い熊, 2026-12-30).
        var loadedWith = percent()
        val controls = Controls(
            activity,
            withRuler = true,
            get = ::percent,
            set = { KakoSiteZoom.set(shown.first, it, shown.second) },
            settled = {
                if (percent() != loadedWith && page(store.state) == shown) {
                    loadedWith = percent()
                    activity.components.useCases.sessionUseCases.reload(tabId)
                }
            },
        )
        controls.line.addView(
            pill(activity, "✕", R.string.kako_zoom_close, square = true) { dialog.dismiss() },
            gap(activity),
        )
        val panel = LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = GradientDrawable().apply {
                cornerRadius = activity.kakoDp(PANEL_RADIUS_DP).toFloat()
                setColor(KakoTheme.color(activity, KakoSlot.DIALOG_BACKGROUND))
                setStroke(activity.kakoDp(PANEL_FRAME_DP), KakoTheme.color(activity, KakoSlot.DIALOG_BORDER))
            }
            val pad = activity.kakoDp(PANEL_PAD_DP)
            setPadding(pad, pad, pad, pad)
            addView(name)
            addView(controls.view)
        }

        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.setContentView(panel)
        dialog.setCanceledOnTouchOutside(false)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            // The page behind stays in use, so that the size can be judged by scrolling it.
            addFlags(WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL)
            setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL)
            setLayout(WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT)
            attributes = attributes.apply { y = activity.kakoDp(ABOVE_EDGE_DP) }
        }

        val watching = store.observeManually { state ->
            val now = page(state)
            when {
                now == null -> dialog.dismiss()
                now != shown -> {
                    // A value still on its way belongs to the site it was chosen for.
                    controls.flush()
                    shown = now
                    loadedWith = percent()
                    name.text = KakoSiteZoom.readable(now.first)
                    controls.refresh()
                }
            }
        }
        // Another screen of the app — the home page, the menu, the settings — ends the bar.
        val navigation = activity.findNavController(R.id.container)
        val here = navigation.currentDestination?.id
        val leaving = NavController.OnDestinationChangedListener { _, destination, _ ->
            if (destination.id != here) dialog.dismiss()
        }
        val closing = object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) = Unit
            override fun onViewDetachedFromWindow(v: View) = dialog.dismiss()
        }
        dialog.setOnDismissListener {
            controls.rest()
            watching.unsubscribe()
            navigation.removeOnDestinationChangedListener(leaving)
            activity.window.decorView.removeOnAttachStateChangeListener(closing)
        }
        dialog.show()
        watching.resume()
        navigation.addOnDestinationChangedListener(leaving)
        activity.window.decorView.addOnAttachStateChangeListener(closing)
    }

    /** Shows every site that has a zoom of its own, each with the controls of the bar. */
    fun showSites(context: Context, onClosed: () -> Unit) {
        val sites = KakoSiteZoom.sites()
        val list = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val side = context.kakoDp(LIST_PAD_DP)
            setPadding(side, context.kakoDp(PANEL_PAD_DP), side, 0)
        }
        if (sites.isEmpty()) list.addView(note(context, context.getString(R.string.kako_zoom_sites_empty)))
        sites.forEach { host ->
            list.addView(note(context, KakoSiteZoom.readable(host)))
            list.addView(
                Controls(
                    context,
                    withRuler = false,
                    get = { KakoSiteZoom.percent(host, private = false) },
                    set = { KakoSiteZoom.set(host, it, private = false) },
                    settled = {},
                ).view,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                ).apply { bottomMargin = context.kakoDp(LIST_GAP_DP) },
            )
        }
        val builder = AlertDialog.Builder(context)
            .setTitle(R.string.kako_zoom_sites_row)
            .setView(ScrollView(context).apply { addView(list) })
            .setPositiveButton(R.string.kako_zoom_close, null)
            .setOnDismissListener { onClosed() }
        if (sites.isNotEmpty()) {
            builder.setNeutralButton(R.string.kako_zoom_sites_reset_all) { _, _ -> confirmClear(context, onClosed) }
        }
        builder.create().applyKakoBorder().show()
    }

    private fun confirmClear(context: Context, onCleared: () -> Unit) {
        AlertDialog.Builder(context)
            .setTitle(R.string.kako_zoom_sites_reset_all)
            .setMessage(R.string.kako_zoom_sites_reset_all_message)
            .setPositiveButton(R.string.kako_zoom_sites_reset_all) { _, _ ->
                KakoSiteZoom.clear()
                onCleared()
            }
            .setNegativeButton(android.R.string.cancel, null)
            .create()
            .applyKakoBorder()
            .show()
    }

    /**
     * −, the value, + and Reset, in one line, and under them the ruler where there is one.
     *
     * The value on the bar follows the finger at once. [set] lays the page out anew, so during a drag
     * or a held button it is called a few times a second only. [settled] is called when the value has
     * come to rest: at the end of a drag, and a moment after the last touch of a button.
     */
    private class Controls(
        context: Context,
        withRuler: Boolean,
        private val get: () -> Int,
        private val set: (Int) -> Unit,
        private val settled: () -> Unit,
    ) {
        private val main = Handler(Looper.getMainLooper())
        private var percent = get()
        private var waiting = false
        private var lastSet = 0L
        private val setNow = Runnable { flush() }
        private val settle = Runnable { rest() }

        private val smaller = pill(context, "−", R.string.kako_zoom_smaller, square = true) { tap(percent - 1) }
        private val larger = pill(context, "+", R.string.kako_zoom_larger, square = true) { tap(percent + 1) }
        private val reset = pill(context, context.getString(R.string.kako_zoom_reset), null) {
            tap(KakoSiteZoom.NORMAL)
        }
        private val value = TextView(context).apply {
            gravity = Gravity.CENTER
            textSize = VALUE_TEXT_SP
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(KakoTheme.color(context, KakoSlot.DIALOG_TEXT))
            minWidth = context.kakoDp(VALUE_WIDTH_DP)
        }
        private val ruler = if (withRuler) {
            KakoZoomRuler(
                context,
                onMove = {
                    main.removeCallbacks(settle)
                    move(it)
                },
                onRest = ::rest,
            )
        } else {
            null
        }

        /** The line of the buttons. */
        val line = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            addView(smaller)
            addView(value)
            addView(larger)
            addView(reset, gap(context))
        }

        val view = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(line)
            ruler?.let {
                addView(
                    it,
                    LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                    ).apply { topMargin = context.kakoDp(PILL_GAP_DP) },
                )
            }
        }

        init {
            holdToRepeat(smaller, -1)
            holdToRepeat(larger, 1)
            refresh()
        }

        /** Takes the value from the store again: the tab is at another site. */
        fun refresh() {
            main.removeCallbacks(settle)
            percent = get()
            show()
            ruler?.show(percent)
        }

        /** Hands over a value that is still waiting for its turn. */
        fun flush() {
            main.removeCallbacks(setNow)
            if (!waiting) return
            waiting = false
            lastSet = SystemClock.uptimeMillis()
            set(percent)
        }

        /** The value has come to rest. Also the end of the bar. */
        fun rest() {
            main.removeCallbacks(settle)
            flush()
            settled()
        }

        private fun move(to: Int): Boolean {
            val next = to.coerceIn(KakoSiteZoom.MIN, KakoSiteZoom.MAX)
            if (next == percent) return false
            percent = next
            show()
            if (!waiting) {
                waiting = true
                val since = SystemClock.uptimeMillis() - lastSet
                main.postDelayed(setNow, (PAGE_EVERY_MS - since).coerceAtLeast(0))
            }
            return true
        }

        private fun tap(to: Int) {
            if (move(to)) ruler?.show(percent)
            flush()
            settleSoon()
        }

        private fun settleSoon() {
            main.removeCallbacks(settle)
            main.postDelayed(settle, REST_AFTER_MS)
        }

        /** A held button goes on by one percent at a time, slowly at first. */
        @SuppressLint("ClickableViewAccessibility")
        private fun holdToRepeat(button: View, by: Int) {
            var every = 0L
            val repeat = object : Runnable {
                override fun run() {
                    main.removeCallbacks(settle)
                    if (button.isAttachedToWindow && move(percent + by)) {
                        ruler?.show(percent)
                        every = (every * REPEAT_FASTER).toLong().coerceAtLeast(REPEAT_FASTEST_MS)
                        main.postDelayed(this, every)
                    } else {
                        // At the end of the range the button is off, and hears no more of the finger.
                        settleSoon()
                    }
                }
            }
            button.setOnLongClickListener {
                every = REPEAT_FIRST_MS
                repeat.run()
                true
            }
            button.setOnTouchListener { _, event ->
                val ends = event.actionMasked == MotionEvent.ACTION_UP ||
                    event.actionMasked == MotionEvent.ACTION_CANCEL
                if (ends && every > 0) {
                    every = 0
                    main.removeCallbacks(repeat)
                    settleSoon()
                }
                false
            }
        }

        private fun show() {
            value.text = value.context.getString(R.string.kako_zoom_percent, percent)
            enable(smaller, percent > KakoSiteZoom.MIN)
            enable(larger, percent < KakoSiteZoom.MAX)
            enable(reset, percent != KakoSiteZoom.NORMAL)
        }

        private fun enable(view: View, on: Boolean) {
            view.isEnabled = on
            view.alpha = if (on) 1f else KakoTheme.DISABLED_ALPHA
        }
    }

    private fun note(context: Context, text: String) = TextView(context).apply {
        this.text = text
        textSize = NOTE_TEXT_SP
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.MIDDLE
        maxWidth = context.kakoDp(NAME_MAX_DP)
        setTextColor(KakoTheme.color(context, KakoSlot.NOTE))
        setPadding(0, 0, 0, context.kakoDp(PANEL_PAD_DP) / 2)
    }

    private fun pill(
        context: Context,
        text: String,
        description: Int?,
        square: Boolean = false,
        onClick: () -> Unit,
    ) = TextView(context).apply {
        this.text = text
        description?.let { contentDescription = context.getString(it) }
        gravity = Gravity.CENTER
        textSize = PILL_TEXT_SP
        setTextColor(KakoTheme.color(context, KakoSlot.BUTTON_TEXT))
        background = context.kakoPillBackground(main = false)
        minHeight = context.kakoDp(PILL_HEIGHT_DP)
        minWidth = context.kakoDp(PILL_WIDTH_DP)
        val side = if (square) 0 else context.kakoDp(PILL_PAD_DP)
        setPadding(side, 0, side, 0)
        setOnClickListener { onClick() }
    }

    private fun gap(context: Context) =
        LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { marginStart = context.kakoDp(PILL_GAP_DP) }

    private const val PANEL_RADIUS_DP = 24f
    private const val PANEL_FRAME_DP = 2f
    private const val PANEL_PAD_DP = 12f
    private const val ABOVE_EDGE_DP = 24f
    private const val LIST_PAD_DP = 24f
    private const val LIST_GAP_DP = 16f
    private const val NAME_MAX_DP = 280f
    private const val PILL_HEIGHT_DP = 44f
    private const val PILL_WIDTH_DP = 52f
    private const val PILL_PAD_DP = 14f
    private const val PILL_GAP_DP = 8f
    private const val PAGE_EVERY_MS = 160L
    private const val REST_AFTER_MS = 800L
    private const val REPEAT_FIRST_MS = 200L
    private const val REPEAT_FASTEST_MS = 40L
    private const val REPEAT_FASTER = 0.88
    private const val VALUE_WIDTH_DP = 68f
    private const val VALUE_TEXT_SP = 18f
    private const val PILL_TEXT_SP = 16f
    private const val NOTE_TEXT_SP = 13f
}
