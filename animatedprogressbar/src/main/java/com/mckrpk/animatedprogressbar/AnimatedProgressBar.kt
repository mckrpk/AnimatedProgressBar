package com.mckrpk.animatedprogressbar

import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.util.AttributeSet
import android.util.Log
import android.view.View

class AnimatedProgressBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr), DrawingView {

    private var progressChanged = true
    private var animateChange = true

    private var lastDraw = System.currentTimeMillis()

    //Elements to draw
    private var trackDrawer: TrackDrawer?
    private var progressDrawer: ProgressDrawer? = null
    private var snakeDrawer: SnakeDrawer? = null

    private var attrs: ViewProperties

    init {
        context.theme.obtainStyledAttributes(attrs, R.styleable.AnimatedProgressBar, 0, 0).apply {
            try {
                this@AnimatedProgressBar.attrs = ViewProperties(this, context)
            } finally {
                recycle()
            }
        }
        trackDrawer = TrackDrawer(this, this.attrs)
        if (Style.SNAKE == this.attrs.progressStyle) {
            snakeDrawer = SnakeDrawer(this, this.attrs)
        } else {
            progressDrawer = ProgressDrawer(this, this.attrs)
        }
    }

    fun setProgressColor(color: Int) {
        attrs.progressColor = color
        postInvalidate()
    }

    fun setProgressTipColor(color: Int) {
        attrs.progressTipColor = color
        postInvalidate()
    }

    fun setTrackColor(color: Int) {
        attrs.trackColor = color
        postInvalidate()
    }

    fun setAnimDuration(duration: Int) {
        attrs.animDuration = duration
        postInvalidate()
    }

    fun setProgressTipEnabled(enabled: Boolean) {
        attrs.progressTipEnabled = enabled
        postInvalidate()
    }

    fun setProgressStyle(progressStyle: Style) {
        if (attrs.progressStyle == progressStyle) {
            return
        }
        attrs.progressStyle = progressStyle
        if (Style.SNAKE == this.attrs.progressStyle) {
            progressDrawer?.cancel()
            progressDrawer = null
            snakeDrawer = SnakeDrawer(this, this.attrs)
        } else {
            snakeDrawer?.cancel()
            snakeDrawer = null
            progressDrawer = ProgressDrawer(this, this.attrs)
        }
        // On a view that is already laid out nothing else would size the new drawer
        progressDrawer?.onSizeChanged()
        snakeDrawer?.onSizeChanged()
        progressChanged = true
        postInvalidate()
    }

    /**
     * @width in pixels
     */
    fun setLineWidth(width: Int) {
        attrs.lineWidth = width.toFloat()

        trackDrawer?.onSizeChanged()
        progressDrawer?.onSizeChanged()
        snakeDrawer?.onSizeChanged()
        postInvalidate()
    }

    fun setProgress(progress: Int) {
        setProgress(progress, true)
    }

    fun setProgress(progress: Int, animate: Boolean) {
        attrs.progress = progress.toFloat()
        animateChange = animate
        progressChanged = true
        postInvalidate()
    }

    fun setMax(maxProgress: Int) {
        attrs.maxProgress = maxProgress.toFloat()
    }

    private fun showProgress() {
        progressChanged = false
        trackDrawer?.showProgress(attrs.getProgressNormalized(), animateChange)
        progressDrawer?.showProgress(attrs.getProgressNormalized(), animateChange)
        snakeDrawer?.showProgress(attrs.getProgressNormalized(), animateChange)
    }

    //TODO hide from outside
    override fun requestInvalidate() {
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val mDrawStartPosX = paddingLeft.toFloat()
        val mDrawEndPosX = (w - paddingRight).toFloat()
        val mDrawStartPosY = paddingTop.toFloat()
        val mDrawEndPosY = (h - paddingBottom).toFloat()

        attrs.drawRect = RectF(mDrawStartPosX, mDrawStartPosY, mDrawEndPosX, mDrawEndPosY)
        snakeDrawer?.onSizeChanged()
        trackDrawer?.onSizeChanged()
        progressDrawer?.onSizeChanged()

        Log.i("customView", "onSizeChanged: $oldw -> $w, $oldh -> $h")
    }

    //Method doesn't need to be overridden if we don't have particular requirements
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        Log.i("customView", "onMeasure")
        // MeasureSpecs contain size and specs that can be obtained in the following way:
        // val specMode = View.MeasureSpec.getMode(widthMeasureSpec)
        // val specSize = View.MeasureSpec.getSize(widthMeasureSpec)

        val defaultHeight =
            context.resources.getDimensionPixelSize(R.dimen.animated_progress_bar_min_height)
        val minHeight = defaultHeight.coerceAtLeast((attrs.lineWidth * 3).toInt())

        //Remember to take paddings into account
        val minw = paddingLeft + suggestedMinimumWidth + paddingRight
        val minh = paddingTop + minHeight + paddingBottom

        //Call this to get final width and height with respect of measure spec
        val w = resolveSizeAndState(minw, widthMeasureSpec, 1)
        val h = resolveSizeAndState(minh, heightMeasureSpec, 0)

        //This call is required
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val time = System.currentTimeMillis() - lastDraw
//        Log.i("customView", "Previous draw: $time${if (time > 25) "<----------------" else ""}")
        if (progressChanged) {
            showProgress()
        }

        lastDraw = System.currentTimeMillis()

        trackDrawer?.draw(canvas)
        snakeDrawer?.draw(canvas)
        progressDrawer?.draw(canvas)
    }

    enum class Style {
        LINE,
        SNAKE
    }
}

internal interface DrawingView {
    fun requestInvalidate()
}
