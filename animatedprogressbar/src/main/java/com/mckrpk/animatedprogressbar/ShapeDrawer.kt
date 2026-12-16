package com.mckrpk.animatedprogressbar

import android.graphics.Canvas

internal abstract class ShapeDrawer {
    abstract fun onSizeChanged()
    /**
     * @targetProgress should be normalized to value from 0 to 1
     * @animate when false, the final state is shown at once
     */
    abstract fun showProgress(targetProgress: Float, animate: Boolean)
    abstract fun draw(canvas: Canvas)
    abstract fun cancel()

}