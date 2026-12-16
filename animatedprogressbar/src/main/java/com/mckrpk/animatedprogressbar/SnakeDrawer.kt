package com.mckrpk.animatedprogressbar

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.view.animation.DecelerateInterpolator
import kotlin.math.*

internal class SnakeDrawer(private val listener: DrawingView, private val attrs: ViewProperties) :
    ShapeDrawer() {

    private var snakePath: Path = Path()
    private lateinit var snakeClipPath: Path
    private lateinit var snakeTipRect: RectF

    // Trail of the head, one point per animation frame. Points are fractions of the width and
    // the amplitude, not pixels, so they survive a size change
    private val snakePoints = mutableListOf<SnakePoint>()
    private var progressAnimator: ValueAnimator? = null

    private var middleY: Float = 0f
    private var longLine = true
    private var targetProgress = 0f

    override fun onSizeChanged() {
        middleY = (attrs.drawRect.top + attrs.drawRect.bottom) / 2
        attrs.snakePaint.strokeWidth = attrs.lineWidth

        val lineTopY = attrs.drawRect.top + (attrs.drawRect.height() - attrs.lineWidth) / 2
        val lineBottomY = lineTopY + attrs.lineWidth

        snakeTipRect = RectF(attrs.drawRect.left, lineTopY, attrs.drawRect.left, lineBottomY)

        val trackRect = RectF(attrs.drawRect.left, lineTopY, attrs.drawRect.right, lineBottomY)

        snakeClipPath = Path().apply {
            addRoundRect(trackRect, attrs.cornerRadius, attrs.cornerRadius, Path.Direction.CW)
        }
        updatePath()
    }

    override fun showProgress(targetProgress: Float, animate: Boolean) {
        val angleMax = 5f * PI.toFloat()
        val isInverse = Math.random() < 0.5

        progressAnimator?.cancel()
        snakePoints.clear()
        this.targetProgress = targetProgress
        updatePath()

        if (targetProgress == 0f) {
            return
        }

        progressAnimator = ValueAnimator.ofFloat(0f, angleMax).apply {
            duration = attrs.animDuration.toLong()
            interpolator = DecelerateInterpolator(1f)
            addUpdateListener { animation ->
                val angle = animation.animatedValue as Float
                val sineValue = sin(if (isInverse) -1 * angle else angle)
                snakePoints.add(SnakePoint(angle / angleMax, sineValue))
                updatePath()
                listener.requestInvalidate()
            }
        }
        progressAnimator?.start()
        if (!animate) progressAnimator?.end()
    }

    /** Rebuilds the snake from [snakePoints] for the current size; the last point is the head. */
    private fun updatePath() {
        snakePath.rewind()
        val head = snakePoints.lastOrNull()
        if (head == null) {
            snakeTipRect.setEmpty()
            return
        }

        val progressFactor = min(max(ln(targetProgress + 0.2) + 1.5, 0.0), 1.0).toFloat()
        val amplitudeMax = ((attrs.drawRect.height() / 2) - attrs.cornerRadius) * progressFactor
        val targetLineWidth = targetProgress * attrs.drawRect.width()
        longLine = targetLineWidth > attrs.lineWidth
        val progressRange = if (longLine) targetLineWidth - attrs.lineWidth else targetLineWidth
        val xCoordStart = attrs.drawRect.left + (attrs.cornerRadius * if (longLine) 1 else -1)
        // The snake straightens as the animation goes on
        val amplitude = amplitudeMax * (1 - head.progress)

        snakePath.moveTo(xCoordStart, middleY)
        snakePoints.forEachIndexed { index, point ->
            val positionFactor = index.toFloat() / max(snakePoints.lastIndex, 1)
            snakePath.lineTo(
                xCoordStart + point.progress * progressRange,
                middleY + point.sine * amplitude * positionFactor
            )
        }

        val headX = xCoordStart + head.progress * progressRange
        val headY = middleY + head.sine * amplitude
        snakeTipRect.set(
            headX - attrs.cornerRadius,
            headY - attrs.cornerRadius,
            headX + attrs.cornerRadius,
            headY + attrs.cornerRadius
        )
    }

    override fun draw(canvas: Canvas) {
        canvas.save()
        if (!longLine) {
            canvas.clipPath(snakeClipPath)
        }

        canvas.drawPath(snakePath, attrs.snakePaint)
        if (attrs.progressTipEnabled) {
            canvas.drawOval(snakeTipRect, attrs.progressTipPaint)
        }

        canvas.restore()
    }

    override fun cancel() {
        progressAnimator?.cancel()
    }


    private class SnakePoint(val progress: Float, val sine: Float)
}