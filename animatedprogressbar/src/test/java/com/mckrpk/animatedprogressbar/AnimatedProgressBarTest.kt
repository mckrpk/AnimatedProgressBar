package com.mckrpk.animatedprogressbar

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Looper
import android.view.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowChoreographer
import java.time.Duration

/** Draws the view into a bitmap and measures where the track and the progress end. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class AnimatedProgressBarTest {

    @Before
    fun runAnimationsFrameByFrame() {
        // By default Robolectric plays a whole animation as soon as the looper is idle
        ShadowChoreographer.setPaused(true)
        ShadowChoreographer.setFrameDelay(frame)
    }

    private fun bar(style: AnimatedProgressBar.Style = AnimatedProgressBar.Style.LINE) =
        AnimatedProgressBar(RuntimeEnvironment.getApplication()).apply {
            setProgressStyle(style)
            setTrackColor(Color.GREEN)
            setProgressTipColor(Color.RED)
            setLineWidth(10)
            setAnimDuration(DURATION)
            setPadding(PADDING, 0, PADDING, 0)
        }

    private fun AnimatedProgressBar.resize(contentWidth: Int) {
        val width = contentWidth + 2 * PADDING
        measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(HEIGHT, View.MeasureSpec.EXACTLY)
        )
        layout(0, 0, width, HEIGHT)
    }

    private fun AnimatedProgressBar.render(): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also { draw(Canvas(it)) }

    private fun AnimatedProgressBar.animate(millis: Int) {
        render() // the animation starts in onDraw
        repeat(millis / FRAME) { shadowOf(Looper.getMainLooper()).idleFor(frame) }
    }

    /** Right edge of [color], relative to the content; -1 when it isn't drawn at all. */
    private fun Bitmap.rightEdge(color: Int): Int {
        val x = (width - 1 downTo 0).firstOrNull { x ->
            (0 until height).any { y -> getPixel(x, y) == color }
        }
        return if (x == null) -1 else x + 1 - PADDING
    }

    private fun AnimatedProgressBar.assertDrawn(track: Int, progress: Int) {
        val bitmap = render()
        assertEquals("track", track.toFloat(), bitmap.rightEdge(Color.GREEN).toFloat(), 2f)
        assertEquals("progress", progress.toFloat(), bitmap.rightEdge(Color.RED).toFloat(), 2f)
    }

    private fun forEachStyle(test: (AnimatedProgressBar) -> Unit) =
        AnimatedProgressBar.Style.values().forEach { style ->
            try {
                test(bar(style))
            } catch (e: AssertionError) {
                throw AssertionError("$style: ${e.message}", e)
            }
        }

    @Test
    fun `progress set without animation before layout is drawn at once`() = forEachStyle {
        it.setProgress(50, false)
        it.resize(400)
        it.assertDrawn(track = 400, progress = 200)
    }

    @Test
    fun `progress set without animation after an animation replaces the old value`() =
        forEachStyle {
            it.resize(400)
            it.setProgress(80)
            it.animate(2 * DURATION)
            it.assertDrawn(track = 400, progress = 320)

            it.setProgress(20, false)
            it.assertDrawn(track = 400, progress = 80)
        }

    @Test
    fun `progress set without animation stops a running animation`() = forEachStyle {
        it.resize(400)
        it.setProgress(80)
        it.animate(DURATION / 4)

        it.setProgress(30, false)
        it.assertDrawn(track = 400, progress = 120)
        it.animate(2 * DURATION)
        it.assertDrawn(track = 400, progress = 120)
    }

    @Test
    fun `zero progress set without animation clears the progress`() = forEachStyle {
        it.resize(400)
        it.setProgress(80, false)
        it.render()

        it.setProgress(0, false)
        it.assertDrawn(track = 400, progress = 0)
    }

    @Test
    fun `resize after an animation keeps the progress`() = forEachStyle {
        it.resize(400)
        it.setProgress(50)
        it.animate(2 * DURATION)

        it.resize(600)
        it.assertDrawn(track = 600, progress = 300)
        it.resize(200)
        it.assertDrawn(track = 200, progress = 100)
    }

    @Test
    fun `resize during an animation ends at the new width`() = forEachStyle {
        it.resize(400)
        it.setProgress(50)
        it.animate(DURATION / 4)

        it.resize(600)
        it.animate(2 * DURATION)
        it.assertDrawn(track = 600, progress = 300)
    }

    @Test
    fun `line width change after an animation keeps the progress`() = forEachStyle {
        it.resize(400)
        it.setProgress(50)
        it.animate(2 * DURATION)

        it.setLineWidth(20)
        it.assertDrawn(track = 400, progress = 200)
    }

    @Test
    fun `animated progress grows from zero to the target`() = forEachStyle {
        it.resize(400)
        it.setProgress(50)
        it.animate(DURATION / 4)
        val edge = it.render().rightEdge(Color.RED)
        assertTrue("progress in the middle of the animation: $edge", edge in 10..190)

        it.animate(2 * DURATION)
        it.assertDrawn(track = 400, progress = 200)
    }

    @Test
    fun `style change on a drawn view keeps progress set without animation`() = forEachStyle {
        it.resize(400)
        it.setProgress(50, false)
        it.render()

        AnimatedProgressBar.Style.values().forEach { style ->
            it.setProgressStyle(style)
            it.assertDrawn(track = 400, progress = 200)
        }
    }

    @Test
    fun `style change on a drawn view replays the animation`() = forEachStyle {
        it.resize(400)
        it.setProgress(50)
        it.animate(2 * DURATION)

        AnimatedProgressBar.Style.values().forEach { style ->
            it.setProgressStyle(style)
            it.animate(2 * DURATION)
            it.assertDrawn(track = 400, progress = 200)
        }
    }

    @Test
    fun `progress color change is drawn`() = forEachStyle {
        it.setProgressTipEnabled(false)
        it.resize(400)
        it.setProgress(50, false)
        it.render()

        it.setProgressColor(Color.BLUE)
        assertEquals("progress", 200f, it.render().rightEdge(Color.BLUE).toFloat(), 2f)
    }

    private companion object {
        const val DURATION = 1000
        const val FRAME = 16
        val frame: Duration = Duration.ofMillis(FRAME.toLong())
        const val PADDING = 20
        const val HEIGHT = 60
    }
}
