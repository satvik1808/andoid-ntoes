package com.example.infinitenotes.ui.canvas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import com.example.infinitenotes.data.Point
import com.example.infinitenotes.data.Stroke

@Composable
fun InfiniteCanvas(
    strokes: List<Stroke>,
    onStrokesChanged: (List<Stroke>) -> Unit,
    currentPenColor: Color = Color.Black,
    currentPenWidth: Float = 5f,
    allowFingerDrawing: Boolean = true,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    val activePoints = remember { mutableStateListOf<Point>() }

    val latestStrokes by rememberUpdatedState(strokes)
    val latestOnChanged by rememberUpdatedState(onStrokesChanged)
    val latestColor by rememberUpdatedState(currentPenColor)
    val latestWidth by rememberUpdatedState(currentPenWidth)
    val latestAllowFinger by rememberUpdatedState(allowFingerDrawing)

    fun toCanvas(position: Offset, pressure: Float) =
        Point((position.x - offset.x) / scale, (position.y - offset.y) / scale, pressure)

    fun addPoints(change: PointerInputChange) {
        // Include the positions Android grouped together between frames.
        change.historical.forEach { activePoints.add(toCanvas(it.position, change.pressure)) }
        activePoints.add(toCanvas(change.position, change.pressure))
    }

    // Whatever is under the fingers stays under them.
    fun moveCanvas(event: PointerEvent) {
        val centroid = event.calculateCentroid(useCurrent = false)
        if (centroid == Offset.Unspecified) return
        val newScale = (scale * event.calculateZoom()).coerceIn(0.1f, 10f)
        offset = centroid - (centroid - offset) * (newScale / scale) + event.calculatePan()
        scale = newScale
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .background(Color.White)
            // One handler decides between drawing and moving. Two separate ones compete for the
            // same touches, and the first movement of a finger would cancel the pinch.
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var pen: PointerId? = if (down.type == PointerType.Stylus) down.id else null
                    var finger: PointerId? = if (pen == null && latestAllowFinger) down.id else null
                    activePoints.clear()
                    if (pen != null || finger != null) activePoints.add(toCanvas(down.position, down.pressure))
                    down.consume()

                    do {
                        val event = awaitPointerEvent()
                        if (pen == null) {
                            // The pen takes over from a hand that touched the screen first.
                            event.changes.firstOrNull { it.type == PointerType.Stylus && it.changedToDown() }?.let {
                                pen = it.id
                                finger = null
                                activePoints.clear()
                            }
                        }
                        // A second finger means move or zoom, until every finger is lifted.
                        if (finger != null && event.changes.count { it.pressed } > 1) {
                            finger = null
                            activePoints.clear()
                        }
                        val drawing = pen ?: finger
                        if (drawing == null) {
                            moveCanvas(event)
                        } else {
                            event.changes.firstOrNull { it.id == drawing && it.pressed }?.let(::addPoints)
                        }
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })

                    if (activePoints.isNotEmpty()) {
                        latestOnChanged(
                            latestStrokes + Stroke(activePoints.toList(), latestColor.value.toLong(), latestWidth)
                        )
                        activePoints.clear()
                    }
                }
            }
    ) {
        // Finished strokes. Moving the canvas only changes the layer, so they aren't drawn again.
        Canvas(Modifier.fillMaxSize().onCanvas({ offset }, { scale })) {
            drawIntoCanvas { canvas ->
                val paint = strokePaint()
                strokes.forEach {
                    canvas.nativeCanvas.drawStroke(it.points, Color(it.color.toULong()), it.width, paint)
                }
            }
        }
        // The stroke being drawn.
        Canvas(Modifier.fillMaxSize().onCanvas({ offset }, { scale })) {
            drawIntoCanvas { canvas ->
                canvas.nativeCanvas.drawStroke(activePoints, currentPenColor, currentPenWidth, strokePaint())
            }
        }
    }
}

private fun Modifier.onCanvas(offset: () -> Offset, scale: () -> Float) = graphicsLayer {
    translationX = offset().x
    translationY = offset().y
    scaleX = scale()
    scaleY = scale()
    transformOrigin = TransformOrigin(0f, 0f)
}

private fun strokePaint() = android.graphics.Paint().apply {
    strokeCap = android.graphics.Paint.Cap.ROUND
    isAntiAlias = true
}

private fun android.graphics.Canvas.drawStroke(
    points: List<Point>, color: Color, width: Float, paint: android.graphics.Paint
) {
    if (points.isEmpty()) return
    paint.color = color.toArgb()
    if (points.size == 1) {
        val p = points[0]
        paint.style = android.graphics.Paint.Style.FILL
        drawCircle(p.x, p.y, width * p.pressure / 2f, paint)
        return
    }
    paint.style = android.graphics.Paint.Style.STROKE
    for (i in 0 until points.size - 1) {
        val a = points[i]
        val b = points[i + 1]
        paint.strokeWidth = width * (a.pressure + b.pressure) / 2f
        drawLine(a.x, a.y, b.x, b.y, paint)
    }
}
