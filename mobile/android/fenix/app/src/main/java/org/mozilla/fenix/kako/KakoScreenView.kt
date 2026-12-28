/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.app.Activity
import android.app.Application
import android.graphics.Rect
import android.os.Bundle
import android.view.SurfaceView
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.annotation.MainThread
import androidx.core.view.children
import mozilla.components.browser.state.selector.findCustomTab
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.state.SessionState
import mozilla.components.concept.toolbar.ScrollableToolbar
import mozilla.components.feature.intent.ext.getSessionId
import mozilla.components.support.ktx.android.view.findViewInHierarchy
import mozilla.components.support.utils.toSafeIntent
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.fenix.R
import org.mozilla.fenix.customtabs.ExternalAppBrowserActivity
import org.mozilla.fenix.ext.components
import java.lang.ref.WeakReference
import kotlin.math.roundToInt

/**
 * Which page is on the screen, and which part of the screen it fills — for the automation
 * method `screen_state`. Everything is measured from the views as they stand at that moment,
 * so the present offset of the bars that scroll away is in it.
 */
object KakoScreenView {
    private var latest = WeakReference<Activity>(null)

    /** Called once, from the application, before any activity exists. */
    fun install(app: Application) = app.registerActivityLifecycleCallbacks(watcher)

    /** The page in view: that of the custom tab when one is open, else the selected tab's. */
    @MainThread
    fun session(): SessionState? {
        val activity = latest.get() ?: return null
        val state = activity.components.core.store.state
        return if (activity is ExternalAppBrowserActivity) {
            activity.intent.toSafeIntent().getSessionId()?.let { state.findCustomTab(it) }
        } else {
            state.selectedTab
        }
    }

    /**
     * The part of the screen in which the page is uncovered, in screen pixels: the engine view
     * without the bars at its top and bottom. Null when no page is shown, as on the home page;
     * empty when a bar covers all of it, as the address bar does with its suggestions.
     */
    @MainThread
    fun visibleArea(): Rect? {
        val activity = latest.get() ?: return null
        val engine = activity.findViewById<View>(R.id.engineView)?.takeIf { it.isShown } ?: return null
        val layout = activity.findViewById<ViewGroup>(R.id.browserLayout) ?: return null
        val page = activity.findViewById<View>(R.id.swipeRefresh)
        val area = onScreen(engine)
        if (!area.intersect(onScreen(layout))) return Rect()

        val bars = layout.children
            .filter { it !== page && it.isShown && it.height > 0 && it.width >= layout.width * BAR_WIDTH }
            .map { onScreen(it) to (it is ScrollableToolbar) }
            // From the edges inwards, so that a bar that stands on another one counts too.
            .sortedBy { (bar, _) -> minOf(bar.top - area.top, area.bottom - bar.bottom) }
        for ((bar, isToolbar) in bars) {
            val atTop = bar.top <= area.top
            val atBottom = bar.bottom >= area.bottom
            when {
                // A full-size layer that is no toolbar may be see-through: it hides nothing.
                atTop && atBottom -> if (isToolbar) return Rect()
                atTop -> area.top = maxOf(area.top, bar.bottom)
                atBottom -> area.bottom = minOf(area.bottom, bar.top)
            }
            if (area.top >= area.bottom) return Rect()
        }
        return area
    }

    /**
     * The words of the page's [answer] whose centre is in [area], moved to where the page is on the
     * screen: `[text, left, top, right, bottom, block]`. The page counts from the corner of the
     * surface it is drawn on; only the views know where that is while the bars slide.
     */
    @MainThread
    fun onScreen(area: Rect, answer: JSONObject): JSONArray {
        val surface = surface() ?: return JSONArray()
        val all = answer.getJSONArray("words")
        val kept = JSONArray()
        for (i in 0 until all.length()) {
            val word = all.getJSONArray(i)
            val box = Rect(word.getInt(LEFT), word.getInt(TOP), word.getInt(RIGHT), word.getInt(BOTTOM))
            box.offset(surface.left, surface.top)
            if (!area.contains(box.centerX(), box.centerY())) continue
            kept.put(JSONArray(listOf(word.get(0), box.left, box.top, box.right, box.bottom, word.get(BLOCK))))
        }
        return kept
    }

    /**
     * The part of the whole page's picture that is on the screen: the [area] that is not covered,
     * in the pixels of that picture. [picture] says where the page lies on its surface.
     */
    @MainThread
    fun inPicture(area: Rect, surface: Rect, picture: JSONObject): Rect {
        val page = picture.getJSONObject("onSurface")
        val zoom = page.getDouble("zoom")
        val scale = picture.getDouble("scale")
        fun x(at: Int) = ((at - surface.left - page.getDouble("left")) / zoom * scale).roundToInt()
        fun y(at: Int) = ((at - surface.top - page.getDouble("top")) / zoom * scale).roundToInt()
        val width = picture.getInt("width")
        val height = picture.getInt("pageHeight")
        return Rect(
            x(area.left).coerceIn(0, width),
            y(area.top).coerceIn(0, height),
            x(area.right).coerceIn(0, width),
            y(area.bottom).coerceIn(0, height),
        )
    }

    /** What the views say of the page and its bars at this moment, for the trial. */
    @MainThread
    fun debug(): JSONObject {
        val layout = latest.get()?.findViewById<ViewGroup>(R.id.browserLayout)
        val children = JSONArray()
        layout?.children?.filter { it.isShown && it.height > 0 }?.forEach {
            children.put("${it.javaClass.simpleName} ${onScreen(it).toShortString()} translationY=${it.translationY}")
        }
        return JSONObject()
            .put("surface", surface()?.toShortString())
            .put("children", children)
    }

    /** Where the surface that Gecko draws the page on is on the screen. */
    @MainThread
    fun surface(): Rect? {
        val engine = latest.get()?.findViewById<View>(R.id.engineView) ?: return null
        val drawn = engine.findViewInHierarchy { it is SurfaceView || it is TextureView }
        return onScreen(drawn ?: engine)
    }

    private fun onScreen(view: View): Rect {
        val at = IntArray(2).also(view::getLocationOnScreen)
        return Rect(at[0], at[1], at[0] + view.width, at[1] + view.height)
    }

    /** A bar spans the page; a snackbar, which floats over it, does not. */
    private const val BAR_WIDTH = 0.9f
    private const val LEFT = 1
    private const val TOP = 2
    private const val RIGHT = 3
    private const val BOTTOM = 4
    private const val BLOCK = 5

    private val watcher = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityResumed(activity: Activity) {
            latest = WeakReference(activity)
        }

        override fun onActivityStopped(activity: Activity) {
            if (latest.get() === activity) latest.clear()
        }

        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }
}
