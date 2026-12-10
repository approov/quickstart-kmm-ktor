// The screen of Approov Shapes App Demo (using Kotlin Multiplatform and Ktor)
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

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.accessibility.AccessibilityNodeInfo
import android.view.animation.DecelerateInterpolator
import android.widget.Button
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import io.approov.shapes.Graphic
import io.approov.shapes.Outcome
import io.approov.shapes.Protection
import io.approov.shapes.Tone

/**
 * Draws the Shapes screen: the protection meter, the stage, the result card and the action bar.
 * MainActivity makes the requests and tells this class what to show.
 */
class ShapesScreen(private val activity: Activity, onHello: () -> Unit, onShape: () -> Unit) {
    private val res = activity.resources
    private val protectionView: View = activity.findViewById(R.id.protection)
    private val protectionPath: TextView = activity.findViewById(R.id.protectionPath)
    private val protectionTrack: View = activity.findViewById(R.id.protectionTrack)
    private val protectionNote: TextView = activity.findViewById(R.id.protectionNote)
    private val segments: List<ViewGroup> =
        listOf(R.id.segmentApiKey, R.id.segmentApproov, R.id.segmentSignature).map { activity.findViewById(it) }
    private val stageGraphic: ImageView = activity.findViewById(R.id.stageGraphic)
    private val stageCaption: TextView = activity.findViewById(R.id.stageCaption)
    private val cardScroll: ScrollView = activity.findViewById(R.id.cardScroll)
    private val card: View = activity.findViewById(R.id.card)
    private val pill: TextView = activity.findViewById(R.id.pill)
    private val code: TextView = activity.findViewById(R.id.code)
    private val cardTitle: TextView = activity.findViewById(R.id.cardTitle)
    private val cardBody: TextView = activity.findViewById(R.id.cardBody)
    private val hint: View = activity.findViewById(R.id.hint)
    private val hintText: TextView = activity.findViewById(R.id.hintText)
    private val foot: View = activity.findViewById(R.id.foot)
    private val requestIdView: TextView = activity.findViewById(R.id.requestId)
    private val helloButton: View = activity.findViewById(R.id.helloButton)
    private val shapeButton: View = activity.findViewById(R.id.shapeButton)
    private val helloSpinner: SpinnerView = activity.findViewById(R.id.helloSpinner)
    private val shapeSpinner: SpinnerView = activity.findViewById(R.id.shapeSpinner)

    private var shownGraphic: Graphic? = null
    private var requestId: String? = null

    init {
        val screen: View = activity.findViewById(R.id.screen)
        screen.setOnApplyWindowInsetsListener { view, insets -> applyInsets(view, insets) }
        helloSpinner.color = activity.getColor(R.color.ink)
        shapeSpinner.color = activity.getColor(R.color.on_action_primary)
        helloButton.setOnClickListener { onHello() }
        shapeButton.setOnClickListener { onShape() }
        // The buttons are layouts with a spinner and a label, so say they are buttons
        for (button in listOf(helloButton, shapeButton)) {
            button.accessibilityDelegate = object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.className = Button::class.java.name
                }
            }
        }
        activity.findViewById<View>(R.id.copy).setOnClickListener { copyRequestId() }
        showIdle()
    }

    /** Fills the protection meter for the configured shapes [path]. */
    fun showProtection(path: String, protection: Protection) {
        protectionPath.text = res.getString(R.string.protection_path, path)
        val known = protection.isKnown
        protectionTrack.visibility = if (known) View.VISIBLE else View.GONE
        protectionNote.visibility = if (known) View.VISIBLE else View.GONE
        protectionNote.text = protection.sentence
        protectionView.contentDescription = if (known) protection.accessibilityLabel else "Protection: GET $path"
        val on = listOf(protection.apiKey, protection.approov, protection.signature)
        segments.forEachIndexed { i, segment -> styleSegment(segment, i, on[i]) }
    }

    /** Before the first request: the dashed outline and its caption, and no card. */
    fun showIdle() {
        showGraphic(Graphic.IDLE, res.getString(R.string.stage_idle), animate = false)
        stageCaption.text = res.getString(R.string.idle_caption)
        stageCaption.visibility = View.VISIBLE
    }

    /** While a request is in flight: a spinner in the tapped button, the outline and "Calling <path>…". The card stays. */
    fun showLoading(hello: Boolean, path: String) {
        (if (hello) helloSpinner else shapeSpinner).start()
        showGraphic(Graphic.IDLE, res.getString(R.string.stage_idle), animate = shownGraphic != Graphic.IDLE)
        stageCaption.text = res.getString(R.string.loading_caption, path)
        stageCaption.visibility = View.VISIBLE
    }

    /** Shows the result of a request on the stage and in the card. */
    fun showOutcome(outcome: Outcome, animate: Boolean = true) {
        helloSpinner.stop()
        shapeSpinner.stop()
        stageCaption.visibility = View.GONE
        showGraphic(outcome.graphic, stageLabel(outcome), animate)

        pill.text = outcome.pill
        pill.backgroundTintList = ColorStateList.valueOf(activity.getColor(when (outcome.tone) {
            Tone.OK -> R.color.status_ok
            Tone.ERROR -> R.color.status_error
            Tone.NETWORK -> R.color.status_network
        }))
        setText(code, outcome.code)
        cardTitle.text = outcome.title
        setText(cardBody, outcome.body)
        hint.visibility = if (outcome.hint != null) View.VISIBLE else View.GONE
        hintText.text = outcome.hint
        requestId = outcome.requestId
        foot.visibility = if (requestId != null) View.VISIBLE else View.GONE
        requestIdView.text = requestId?.let { res.getString(R.string.request_id, it.take(8)) }

        cardScroll.scrollTo(0, 0)
        if (cardScroll.visibility != View.VISIBLE || animate) {
            cardScroll.visibility = View.VISIBLE
            if (animate) {
                card.alpha = 0f
                card.animate().alpha(1f).setDuration(120).start()
            }
        }
    }

    private fun stageLabel(outcome: Outcome): String = when (outcome.graphic) {
        Graphic.CIRCLE, Graphic.SQUARE, Graphic.TRIANGLE, Graphic.RECTANGLE -> outcome.title
        Graphic.HELLO -> res.getString(R.string.stage_hello)
        Graphic.REJECTED -> res.getString(R.string.stage_rejected)
        Graphic.OFFLINE -> res.getString(R.string.stage_offline)
        Graphic.IDLE -> res.getString(if (outcome.isShape) R.string.stage_unknown else R.string.stage_idle)
    }

    // Sets the stage graphic. A new graphic enters with scale 0.92 to 1 and a fade over 180 ms, with no scale when
    // animations are off.
    private fun showGraphic(graphic: Graphic, label: String, animate: Boolean) {
        stageGraphic.contentDescription = label
        if (graphic == shownGraphic) return
        shownGraphic = graphic
        stageGraphic.setImageResource(when (graphic) {
            Graphic.IDLE -> R.drawable.stage_outline
            Graphic.HELLO -> R.drawable.stage_mark_hello
            Graphic.CIRCLE -> R.drawable.stage_circle
            Graphic.SQUARE -> R.drawable.stage_square
            Graphic.TRIANGLE -> R.drawable.stage_triangle
            Graphic.RECTANGLE -> R.drawable.stage_rectangle
            Graphic.REJECTED -> R.drawable.stage_rejected
            Graphic.OFFLINE -> R.drawable.stage_offline
        })
        if (!animate) return
        val scale = if (reduceMotion(activity)) 1f else 0.92f
        stageGraphic.alpha = 0f
        stageGraphic.scaleX = scale
        stageGraphic.scaleY = scale
        stageGraphic.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(180)
            .setInterpolator(DecelerateInterpolator()).start()
    }

    // Filled segments are action-primary with a tick. Empty ones are surface-sunken with a hairline edge.
    // The outer ends are fully rounded and the inner corners 4dp, so the row reads as one meter.
    private fun styleSegment(segment: ViewGroup, index: Int, on: Boolean) {
        val inner = res.getDimension(R.dimen.meter_inner_radius)
        val outer = res.getDimension(R.dimen.meter_height) / 2
        val rtl = segment.layoutDirection == View.LAYOUT_DIRECTION_RTL
        val left = when (index) { 0 -> if (rtl) inner else outer; 2 -> if (rtl) outer else inner; else -> inner }
        val right = when (index) { 0 -> if (rtl) outer else inner; 2 -> if (rtl) inner else outer; else -> inner }
        segment.background = GradientDrawable().apply {
            cornerRadii = floatArrayOf(left, left, right, right, right, right, left, left)
            setColor(activity.getColor(if (on) R.color.action_primary else R.color.surface_sunken))
            if (!on) setStroke(res.getDimensionPixelSize(R.dimen.meter_line), activity.getColor(R.color.line))
        }
        val label = segment.getChildAt(0) as TextView
        label.setTextColor(activity.getColor(if (on) R.color.on_action_primary else R.color.ink_muted))
        label.typeface = Typeface.create(if (on) "sans-serif-medium" else "sans-serif", Typeface.NORMAL)
        label.setCompoundDrawablesRelativeWithIntrinsicBounds(if (on) R.drawable.ic_tick else 0, 0, 0, 0)
    }

    private fun setText(view: TextView, text: String?) {
        view.text = text
        view.visibility = if (text.isNullOrEmpty()) View.GONE else View.VISIBLE
    }

    // Copies the full request ID, for support tickets
    private fun copyRequestId() {
        val id = requestId ?: return
        val clipboard = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(res.getString(R.string.copy_request_id), id))
        val copied = res.getString(R.string.request_id_copied)
        // Android 13 and later show their own clipboard confirmation, so only announce it there
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) card.announceForAccessibility(copied)
        else Toast.makeText(activity, copied, Toast.LENGTH_SHORT).show()
    }

    // Keeps the screen inside the safe area: the status bar, the navigation bar and any display cutout
    private fun applyInsets(view: View, insets: WindowInsets): WindowInsets {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
        } else {
            @Suppress("DEPRECATION")
            view.setPadding(insets.systemWindowInsetLeft, insets.systemWindowInsetTop,
                insets.systemWindowInsetRight, insets.systemWindowInsetBottom)
        }
        return insets
    }
}
