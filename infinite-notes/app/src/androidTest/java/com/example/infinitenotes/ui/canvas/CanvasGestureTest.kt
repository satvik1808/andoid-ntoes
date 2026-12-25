package com.example.infinitenotes.ui.canvas

import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import com.example.infinitenotes.data.Stroke
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Moves the canvas with real multi-touch input, then draws a dot to see which canvas point is under it. */
class CanvasGestureTest {
    @get:Rule val rule = createComposeRule()
    private var strokes by mutableStateOf(emptyList<Stroke>())
    private lateinit var view: View

    private fun show(finger: Boolean = true) = rule.setContent {
        view = LocalView.current
        InfiniteCanvas(strokes, { strokes = it }, allowFingerDrawing = finger, modifier = Modifier.testTag("canvas"))
    }

    private fun touch(block: TouchInjectionScope.() -> Unit) {
        rule.onNodeWithTag("canvas").performTouchInput(block)
        rule.waitForIdle()
    }

    /** The canvas point under this screen position. */
    private fun canvasAt(p: Offset): Offset {
        touch { down(p); up() }
        val dot = strokes.last().points.first()
        strokes = strokes.dropLast(1)
        rule.waitForIdle()
        return Offset(dot.x, dot.y)
    }

    private fun near(want: Offset, got: Offset, slack: Float = 1.5f) {
        assertEquals("x", want.x, got.x, slack)
        assertEquals("y", want.y, got.y, slack)
    }

    private fun TouchInjectionScope.drag(a0: Offset, a1: Offset, b0: Offset, b1: Offset, steps: Int = 20) {
        for (i in 1..steps) {
            val t = i / steps.toFloat()
            updatePointerTo(0, a0 + (a1 - a0) * t)
            updatePointerTo(1, b0 + (b1 - b0) * t)
            move()
        }
    }

    @Test fun pinchKeepsWhatIsUnderTheFingers() {
        show()
        val a = Offset(400f, 800f); val b = Offset(600f, 1000f)
        val a2 = Offset(300f, 600f); val b2 = Offset(700f, 1000f)
        touch { down(0, a); down(1, b); drag(a, a2, b, b2); up(1); up(0) }
        assertEquals("a pinch must not draw", 0, strokes.size)
        near(a, canvasAt(a2)); near(b, canvasAt(b2))
    }

    @Test fun pinchWorksWhenTheFirstFingerMovedBeforeTheSecondLanded() {
        show()
        val a0 = Offset(400f, 800f); val a = Offset(430f, 830f); val b = Offset(630f, 1030f)
        val a2 = Offset(330f, 630f); val b2 = Offset(730f, 1030f)
        touch { down(0, a0); moveTo(0, a); down(1, b); drag(a, a2, b, b2); up(1); up(0) }
        assertEquals("a pinch must not draw", 0, strokes.size)
        near(a, canvasAt(a2)); near(b, canvasAt(b2))
    }

    @Test fun smallTwoFingerPanIsNotLost() {
        show()
        val a = Offset(400f, 800f); val b = Offset(600f, 800f); val by = Offset(9f, 6f)
        touch { down(0, a); down(1, b); drag(a, a + by, b, b + by, 5); up(1); up(0) }
        near(a, canvasAt(a + by))
    }

    @Test fun liftingOneFingerDoesNotJump() {
        show()
        val a = Offset(300f, 700f); val b = Offset(700f, 700f); val by = Offset(100f, 50f)
        touch {
            down(0, a); down(1, b); drag(a, a + by, b, b + by); up(1)
            moveTo(0, a + by * 2f); up(0)
        }
        assertEquals(0, strokes.size)
        near(a, canvasAt(a + by * 2f))
    }

    @Test fun oneFingerDraws() {
        show()
        touch { down(Offset(200f, 300f)); moveTo(Offset(300f, 400f)); moveTo(Offset(400f, 500f)); up() }
        assertEquals(1, strokes.size)
        near(Offset(400f, 500f), strokes[0].points.last().let { Offset(it.x, it.y) })
    }

    @Test fun oneFingerPansWhenFingerDrawingIsOff() {
        show(finger = false)
        touch { down(Offset(300f, 300f)); moveTo(Offset(350f, 350f)); moveTo(Offset(500f, 600f)); up() }
        assertEquals(0, strokes.size)
        pen(palm = false)
        near(Offset(400f, 500f) - Offset(200f, 300f), strokes[0].points.first().let { Offset(it.x, it.y) })
    }

    @Test fun palmDoesNotBreakAPenStroke() {
        show(finger = false)
        pen(palm = true)
        assertEquals(1, strokes.size)
        near(Offset(400f, 500f), strokes[0].points.first().let { Offset(it.x, it.y) })
        near(Offset(500f, 560f), strokes[0].points.last().let { Offset(it.x, it.y) })
    }

    /** A pen stroke from (400, 500) to (500, 560). With [palm], a hand touches down half way. */
    private fun pen(palm: Boolean) {
        val t0 = SystemClock.uptimeMillis(); var t = t0
        fun send(action: Int, at: List<Offset>) = rule.runOnUiThread {
            val props = Array(at.size) { i -> MotionEvent.PointerProperties().apply {
                id = i; toolType = if (i == 0) MotionEvent.TOOL_TYPE_STYLUS else MotionEvent.TOOL_TYPE_FINGER } }
            val xy = Array(at.size) { i -> MotionEvent.PointerCoords().apply { x = at[i].x; y = at[i].y; pressure = 1f; size = 1f } }
            t += 10
            val e = MotionEvent.obtain(t0, t, action, at.size, props, xy, 0, 0, 1f, 1f, 0, 0, 0x4002, 0)
            view.dispatchTouchEvent(e); e.recycle()
        }
        val hand = Offset(700f, 900f); val second = 1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT
        send(MotionEvent.ACTION_DOWN, listOf(Offset(400f, 500f)))
        send(MotionEvent.ACTION_MOVE, listOf(Offset(450f, 530f)))
        if (palm) {
            send(MotionEvent.ACTION_POINTER_DOWN or second, listOf(Offset(450f, 530f), hand))
            send(MotionEvent.ACTION_MOVE, listOf(Offset(500f, 560f), hand + Offset(12f, 5f)))
            send(MotionEvent.ACTION_POINTER_UP or second, listOf(Offset(500f, 560f), hand))
        } else send(MotionEvent.ACTION_MOVE, listOf(Offset(500f, 560f)))
        send(MotionEvent.ACTION_UP, listOf(Offset(500f, 560f)))
        rule.waitForIdle()
    }
}
