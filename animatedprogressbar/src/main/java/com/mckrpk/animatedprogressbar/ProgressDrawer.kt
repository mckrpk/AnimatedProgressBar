package com.mckrpk.animatedprogressbar

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.view.animation.DecelerateInterpolator
import kotlin.math.max

internal class ProgressDrawer(
    private val listener: DrawingView,
    private val attrs: ViewProperties
) : ShapeDrawer() {

    private lateinit var progressRect: RectF
    private lateinit var trackRect: RectF
    private lateinit var progressTipRect: RectF
    private val clipPath: Path = Path()

    protected var progressAnimator: ValueAnimator? = null

    // Drawn progress, from 0 to 1. Not in pixels, so it survives a size change
    private var progressFraction = 0f

    override fun onSizeChanged() {
        val lineTopY = attrs.drawRect.top + (attrs.drawRect.height() - attrs.lineWidth) / 2
        val lineBottomY = lineTopY + attrs.lineWidth
        progressRect = RectF(attrs.drawRect.left, lineTopY, attrs.drawRect.left, lineBottomY)
        trackRect = RectF(attrs.drawRect.left, lineTopY, attrs.drawRect.right, lineBottomY)
        progressTipRect = RectF(attrs.drawRect.left, lineTopY, attrs.drawRect.left, lineBottomY)
        clipPath.reset()
        clipPath.addRoundRect(trackRect, attrs.cornerRadius, attrs.cornerRadius, Path.Direction.CW)
        updateRects()
    }

    private fun updateRects() {
        progressRect.right = attrs.drawRect.left + progressFraction * attrs.drawRect.width()
        // Updated even when the tip is hidden, so enabling it later shows it in place
        progressTipRect.right = progressRect.right
        progressTipRect.left = max(attrs.drawRect.left, progressTipRect.right - attrs.lineWidth)
    }

    override fun showProgress(targetProgress: Float, animate: Boolean) {
        progressAnimator?.cancel()

        progressAnimator = ValueAnimator.ofFloat(0f, targetProgress).apply {
            duration = attrs.animDuration.toLong()
            interpolator = DecelerateInterpolator(1f)
            addUpdateListener { animation ->
                progressFraction = animation.animatedValue as Float
                updateRects()
                listener.requestInvalidate()
            }
        }
        progressAnimator?.start()
        if (!animate) progressAnimator?.end()
    }

    override fun draw(canvas: Canvas) {
        val checkpoint = canvas.save()
        canvas.clipPath(clipPath)
        try {
            canvas.drawRoundRect(
                progressRect,
                attrs.cornerRadius,
                attrs.cornerRadius,
                attrs.progressPaint
            )
            if (attrs.progressTipEnabled) {
                canvas.drawRoundRect(
                    progressTipRect,
                    attrs.cornerRadius,
                    attrs.cornerRadius,
                    attrs.progressTipPaint
                )
            }
        } finally {
            canvas.restoreToCount(checkpoint)
        }
    }

    override fun cancel() {
        progressAnimator?.cancel()
    }

}