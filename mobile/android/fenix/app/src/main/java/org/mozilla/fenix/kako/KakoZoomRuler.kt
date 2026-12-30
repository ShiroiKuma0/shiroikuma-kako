/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

package org.mozilla.fenix.kako

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.widget.OverScroller
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * The ruler of the zoom bar: a scale of whole percents, dragged sideways under a fixed mark in the
 * middle. [onMove] gets every percent that comes under the mark, [onRest] is called when the finger
 * is off and the ruler stands still.
 *
 * Hidden from accessibility services: the buttons beside it do the same.
 */
@SuppressLint("ViewConstructor")
internal class KakoZoomRuler(
    context: Context,
    private val onMove: (Int) -> Unit,
    private val onRest: () -> Unit,
) : View(context) {
    private val step = context.kakoDp(STEP_DP).toFloat()
    private val scroller = OverScroller(context)
    private var velocity: VelocityTracker? = null
    private var lastX = 0f
    private var held = false
    private var flying = false
    private var percent = KakoSiteZoom.NORMAL

    /**
     * How far the finger has taken the ruler, in percents, with [CATCH] more of them at 100: there
     * the ruler stands still for that long, and every other percent can still be reached.
     */
    private var travel = KakoSiteZoom.NORMAL.toFloat()

    private val ticks = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = KakoTheme.color(context, KakoSlot.DIALOG_TEXT)
        strokeWidth = context.kakoDp(TICK_DP).toFloat()
        textAlign = Paint.Align.CENTER
        textSize = TEXT_SP * resources.displayMetrics.density * resources.configuration.fontScale
    }
    private val mark = Path()

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** Puts [to] under the mark, without telling anyone. */
    fun show(to: Int) {
        scroller.abortAnimation()
        flying = false
        percent = to
        travel = travelOf(to)
        invalidate()
    }

    private fun travelOf(percent: Int) =
        if (percent > KakoSiteZoom.NORMAL) percent + CATCH else percent.toFloat()

    private fun placeOf(travel: Float) = when {
        travel <= KakoSiteZoom.NORMAL -> travel
        travel <= KakoSiteZoom.NORMAL + CATCH -> KakoSiteZoom.NORMAL.toFloat()
        else -> travel - CATCH
    }

    private fun go(to: Float) {
        travel = to.coerceIn(travelOf(KakoSiteZoom.MIN), travelOf(KakoSiteZoom.MAX))
        val now = placeOf(travel).roundToInt()
        if (now != percent) {
            percent = now
            if (now == KakoSiteZoom.NORMAL) performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
            onMove(now)
        }
        invalidate()
    }

    private fun rest() {
        travel = travelOf(percent)
        invalidate()
        onRest()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                scroller.abortAnimation()
                flying = false
                held = true
                lastX = event.x
                velocity = VelocityTracker.obtain().apply { addMovement(event) }
            }
            MotionEvent.ACTION_MOVE -> if (held) {
                velocity?.addMovement(event)
                go(travel - (event.x - lastX) / step)
                lastX = event.x
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (held) {
                held = false
                velocity?.addMovement(event)
                velocity?.computeCurrentVelocity(MS_PER_SECOND)
                val speed = velocity?.xVelocity ?: 0f
                velocity?.recycle()
                velocity = null
                val flung = event.actionMasked == MotionEvent.ACTION_UP &&
                    abs(speed) > ViewConfiguration.get(context).scaledMinimumFlingVelocity * FLING_FROM
                if (flung) fling(speed) else rest()
            }
        }
        return true
    }

    private fun fling(speed: Float) {
        flying = true
        scroller.fling(
            (travel * step).roundToInt(),
            0,
            (-speed * FLING_PART).roundToInt(),
            0,
            (travelOf(KakoSiteZoom.MIN) * step).roundToInt(),
            (travelOf(KakoSiteZoom.MAX) * step).roundToInt(),
            0,
            0,
        )
        postInvalidateOnAnimation()
    }

    override fun computeScroll() {
        if (!flying) return
        if (scroller.computeScrollOffset()) {
            go(scroller.currX / step)
            postInvalidateOnAnimation()
        } else {
            flying = false
            rest()
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        // As wide as the line of buttons above it, never the reason for a wider bar.
        val width = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.EXACTLY) {
            MeasureSpec.getSize(widthMeasureSpec)
        } else {
            0
        }
        setMeasuredDimension(width, context.kakoDp(HEIGHT_DP))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // On the folded screen the ruler ends near the edge, where a drag would be the system's.
        systemGestureExclusionRects = listOf(Rect(0, 0, width, height))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val middle = width / 2f
        val place = placeOf(travel)
        val top = context.kakoDp(MARK_DP + MARK_GAP_DP).toFloat()
        val reach = middle / step
        val first = ceil(place - reach).toInt().coerceAtLeast(KakoSiteZoom.MIN)
        val last = floor(place + reach).toInt().coerceAtMost(KakoSiteZoom.MAX)
        for (at in first..last) {
            val x = middle + (at - place) * step
            val length = when {
                at % TEN == 0 -> LONG_DP
                at % FIVE == 0 -> MIDDLE_DP
                else -> SHORT_DP
            }
            canvas.drawLine(x, top, x, top + context.kakoDp(length), ticks)
            if (at % TEN == 0) {
                val half = ticks.measureText(at.toString()) / 2
                // A number that would be cut off at the edge is left out.
                if (x - half >= 0 && x + half <= width) {
                    canvas.drawText(at.toString(), x, height - ticks.descent(), ticks)
                }
            }
        }
        val side = context.kakoDp(MARK_DP).toFloat()
        mark.rewind()
        mark.moveTo(middle - side * MARK_HALF, 0f)
        mark.lineTo(middle + side * MARK_HALF, 0f)
        mark.lineTo(middle, side)
        mark.close()
        canvas.drawPath(mark, ticks)
    }

    private companion object {
        const val STEP_DP = 6f
        const val CATCH = 3f
        const val TICK_DP = 1.25f
        const val HEIGHT_DP = 52f
        const val MARK_DP = 9f
        const val MARK_GAP_DP = 2f
        const val MARK_HALF = 0.7f
        const val LONG_DP = 20f
        const val MIDDLE_DP = 15f
        const val SHORT_DP = 10f
        const val TEXT_SP = 12f
        const val TEN = 10
        const val FIVE = 5
        const val MS_PER_SECOND = 1000
        const val FLING_FROM = 4
        const val FLING_PART = 0.5f
    }
}
