// Layout views for Approov Shapes App Demo (using Kotlin Multiplatform and Ktor)
//
// MIT License
//
// Copyright (c) 2016-present, Approov Ltd.
//
// Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated documentation files
// (the "Software"), to deal in the Software without restriction, including without limitation the rights to use, copy, modify, merge,
// publish, distribute, sublicense, and/or sell copies of the Software, and to permit persons to whom the Software is furnished to do so,
// subject to the following conditions:
//
// The above copyright notice and this permission notice shall be included in all copies or substantial portions of the Software.
//
// THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
// MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR
// ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH
// THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.

package io.approov.shapes.android

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.provider.Settings
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import kotlin.math.max
import kotlin.math.min

/** True when the user turned animations off ("Remove animations"): no scale and no spin then. */
fun reduceMotion(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * The screen column: header, stage, card and action bar, top to bottom. The header and action bar take what they
 * need. The card takes what it needs too, but leaves the stage its smallest size and scrolls past that. The stage
 * gets the rest. The column is at most 480dp wide and centred, for tablets.
 */
class ScreenLayout(context: Context, attrs: AttributeSet?) : ViewGroup(context, attrs) {
    private val maxColumnWidth = resources.getDimensionPixelSize(R.dimen.column_max_width)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        val column = min(width - paddingLeft - paddingRight, maxColumnWidth)
        val columnSpec = MeasureSpec.makeMeasureSpec(column, MeasureSpec.EXACTLY)
        val unspecified = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        val header = getChildAt(0)
        val stage = getChildAt(1) as StageView
        val card = getChildAt(2)
        val actions = getChildAt(3)

        header.measure(columnSpec, unspecified)
        actions.measure(columnSpec, unspecified)
        val free = max(0, height - paddingTop - paddingBottom - header.measuredHeight - actions.measuredHeight)
        var cardHeight = 0
        if (card.visibility != GONE) {
            val room = max(0, free - stage.minimumContentHeight(column))
            card.measure(columnSpec, MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST))
            cardHeight = card.measuredHeight
        }
        stage.measure(columnSpec, MeasureSpec.makeMeasureSpec(max(0, free - cardHeight), MeasureSpec.EXACTLY))
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var y = paddingTop
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue
            val x = paddingLeft + (r - l - paddingLeft - paddingRight - child.measuredWidth) / 2
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
            y += child.measuredHeight
        }
    }
}

/**
 * The stage: the graphic and an optional caption, centred together. The graphic is 168dp when there is room and
 * shrinks to 88dp when the card is tall.
 */
class StageView(context: Context, attrs: AttributeSet?) : ViewGroup(context, attrs) {
    private val maxGraphic = resources.getDimensionPixelSize(R.dimen.size_stage)
    private val minGraphic = resources.getDimensionPixelSize(R.dimen.size_stage_min)
    private val gap = resources.getDimensionPixelSize(R.dimen.space_3)
    private val graphic: View get() = getChildAt(0)
    private val caption: View get() = getChildAt(1)

    private fun captionHeight(width: Int): Int {
        if (caption.visibility == GONE) return 0
        val innerWidth = max(0, width - paddingLeft - paddingRight)
        caption.measure(MeasureSpec.makeMeasureSpec(innerWidth, MeasureSpec.AT_MOST),
            MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        return gap + caption.measuredHeight
    }

    /** The height the stage needs with its graphic at the smallest size. */
    fun minimumContentHeight(width: Int): Int = paddingTop + paddingBottom + minGraphic + captionHeight(width)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        val room = height - paddingTop - paddingBottom - captionHeight(width)
        val size = min(max(room, minGraphic), min(maxGraphic, width - paddingLeft - paddingRight))
        graphic.measure(MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY))
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val width = r - l
        val captionPart = if (caption.visibility == GONE) 0 else gap + caption.measuredHeight
        val content = graphic.measuredHeight + captionPart
        var y = paddingTop + max(0, (b - t - paddingTop - paddingBottom - content) / 2)
        val gx = (width - graphic.measuredWidth) / 2
        graphic.layout(gx, y, gx + graphic.measuredWidth, y + graphic.measuredHeight)
        if (caption.visibility != GONE) {
            y += graphic.measuredHeight + gap
            val cx = (width - caption.measuredWidth) / 2
            caption.layout(cx, y, cx + caption.measuredWidth, y + caption.measuredHeight)
        }
    }
}

/** The loading spinner in a button: a ring with a quarter open that turns once every 0.8 seconds. */
class SpinnerView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * resources.displayMetrics.density
    }
    private val bounds = RectF()
    private var still = false
    private val spin = ObjectAnimator.ofFloat(this, View.ROTATION, 0f, 360f).apply {
        duration = 800
        interpolator = LinearInterpolator()
        repeatCount = ValueAnimator.INFINITE
    }

    var color: Int
        get() = paint.color
        set(value) { paint.color = value; invalidate() }

    fun start() {
        still = reduceMotion(context)
        alpha = if (still) 0.6f else 1f
        visibility = VISIBLE
        if (!still) spin.start()
    }

    fun stop() {
        spin.cancel()
        rotation = 0f
        visibility = GONE
    }

    override fun onDraw(canvas: Canvas) {
        val inset = paint.strokeWidth / 2
        bounds.set(inset, inset, width - inset, height - inset)
        canvas.drawArc(bounds, 0f, if (still) 360f else 270f, false, paint)
    }
}
