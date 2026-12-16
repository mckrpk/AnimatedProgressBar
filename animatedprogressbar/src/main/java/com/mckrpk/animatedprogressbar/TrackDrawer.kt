package com.mckrpk.animatedprogressbar

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.RectF
import android.view.animation.DecelerateInterpolator

internal open class TrackDrawer(private val listener: DrawingView, val attrs: ViewProperties) :
    ShapeDrawer() {

    private lateinit var trackRect: RectF
    private var trackAnimator: ValueAnimator? = null

    // Drawn part of the track, from 0 to 1. Not in pixels, so it survives a size change
    private var trackFraction = 0f

    override fun onSizeChanged() {
        val lineTopY = attrs.drawRect.top + (attrs.drawRect.height() - attrs.lineWidth) / 2
        val lineBottomY = lineTopY + attrs.lineWidth
        trackRect = RectF(attrs.drawRect.left, lineTopY, attrs.drawRect.left, lineBottomY)
        updateRect()
    }

    private fun updateRect() {
        trackRect.right = attrs.drawRect.left + trackFraction * attrs.drawRect.width()
    }

    override fun showProgress(targetProgress: Float, animate: Boolean) {
        trackAnimator?.cancel()

        trackAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = attrs.animDuration.toLong() / 2
            interpolator = DecelerateInterpolator(1f)
            addUpdateListener { animation ->
                trackFraction = animation.animatedValue as Float
                updateRect()
                listener.requestInvalidate()
            }
        }
        trackAnimator?.start()
        if (!animate) trackAnimator?.end()
    }

    override fun draw(canvas: Canvas) {
        canvas.drawRoundRect(trackRect, attrs.cornerRadius, attrs.cornerRadius, attrs.trackPaint)
    }

    override fun cancel() {
        trackAnimator?.cancel()
    }

}