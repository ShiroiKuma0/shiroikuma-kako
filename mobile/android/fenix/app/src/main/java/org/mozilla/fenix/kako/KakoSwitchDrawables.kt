/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.RectF
import android.graphics.drawable.Drawable

/**
 * The two parts of a View switch, drawn by the fork itself (161.0.1+014).
 *
 * They were masks — a stroked shape and a dot — coloured through the widget's tint lists. On the settings screens
 * the Material switch showed the track as one filled pill, with the dot lost in it (白い熊, 2026-12-07). These
 * pick their colour from their own state and take no tint and no colour filter, so nothing the widget does to a
 * drawable can fill them.
 */
internal abstract class KakoSwitchPart(private val colors: ColorStateList) : Drawable() {
    protected val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        paint.color = colors.defaultColor
    }

    override fun isStateful(): Boolean = true

    override fun onStateChange(state: IntArray): Boolean {
        val color = colors.getColorForState(state, colors.defaultColor)
        if (color == paint.color) return false
        paint.color = color
        invalidateSelf()
        return true
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    override fun setTintList(tint: ColorStateList?) = Unit

    override fun setTintMode(tintMode: PorterDuff.Mode?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

/** The track: an outline with fully round ends and nothing inside it. */
internal class KakoSwitchTrack(
    private val width: Int,
    private val height: Int,
    private val outline: Float,
    colors: ColorStateList,
) : KakoSwitchPart(colors) {
    private val rect = RectF()

    init {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = outline
    }

    override fun getIntrinsicWidth(): Int = width

    override fun getIntrinsicHeight(): Int = height

    override fun draw(canvas: Canvas) {
        val half = outline / 2f
        rect.set(bounds.left + half, bounds.top + half, bounds.right - half, bounds.bottom - half)
        val radius = rect.height() / 2f
        canvas.drawRoundRect(rect, radius, radius, paint)
    }
}

/** The thumb: a solid dot in the middle of a box half the track's width and all of its height. */
internal class KakoSwitchDot(
    private val boxWidth: Int,
    private val boxHeight: Int,
    private val dot: Int,
    colors: ColorStateList,
) : KakoSwitchPart(colors) {
    init {
        paint.style = Paint.Style.FILL
    }

    override fun getIntrinsicWidth(): Int = boxWidth

    override fun getIntrinsicHeight(): Int = boxHeight

    override fun draw(canvas: Canvas) {
        canvas.drawCircle(bounds.exactCenterX(), bounds.exactCenterY(), dot / 2f, paint)
    }
}
