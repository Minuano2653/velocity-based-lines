package com.example.lines

import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt
import androidx.collection.FloatFloatPair

internal class ArrowDrawingTouchInterceptor(
    private val layer: DrawingEditorLayer
) : EditorTouchInterceptor {
    private val touchPoints: ArrayDeque<FloatFloatPair> = ArrayDeque()
    private val controlPoints = FloatArray(CONTROL_POINTS)
    private var firstPoint: FloatFloatPair = FloatFloatPair(0f, 0f)

    private var pathLength: Double = 0.0
    private val tailIgnorePx = 2.dp
    private val directionLookBackPx = 10.dp

    override fun firstTouch(event: MotionEvent) {
        touchPoints.clear()
        pathLength = 0.0
        val p = FloatFloatPair(event.x, event.y)
        touchPoints.addLast(p)
        firstPoint = p
    }

    @Suppress("NoEarlyReturn")
    override fun nextTouch(event: MotionEvent) {
        if (touchPoints.isEmpty()) {
            return
        }
        val prev = touchPoints.last()
        val next = FloatFloatPair(event.x, event.y)
        pathLength += hypot(
            (next.first - prev.first).toDouble(),
            (next.second - prev.second).toDouble(),
        )
        touchPoints.addLast(next)

        if (touchPoints.size == 2) {
            val first = touchPoints.first()
            layer.line(
                /* startX = */ first.first,
                /* startY = */ first.second,
                /* x1 = */ next.first,
                /* y1 = */ next.second,
            )
        }
        calculateCubicBezier()

        while (touchPoints.size > MAX_BUFFER_SIZE) {
            touchPoints.removeFirst()
        }
    }

    override fun complete(): PhotoEditorCommand {
        val arrow = drawArrowHeadAtEnd()
        val lastPoint = if (touchPoints.size >= 2) touchPoints[touchPoints.size - 2] else null
        if (lastPoint != null && arrow != null) {
            layer.arrow(
                /* startX = */ lastPoint.first,
                /* startY = */ lastPoint.second,
                /* arrowX1 = */ arrow.point1.first,
                /* arrowY1 = */ arrow.point1.second,
                /* arrowX2 = */ arrow.point2.first,
                /* arrowY2 = */ arrow.point2.second,
                true
            )
        }
        return AddLayerCommand(layer)
    }

    private fun drawArrowHeadAtEnd(): Arrow? {
        if (touchPoints.size < 2) return null
        val end = touchPoints.last()

        var anchorIndex = -1
        for (i in touchPoints.size - 2 downTo 0) {
            val dx = touchPoints[i].first - end.first
            val dy = touchPoints[i].second - end.second
            if (hypot(dx.toDouble(), dy.toDouble()) >= tailIgnorePx) {
                anchorIndex = i
                break
            }
        }

        if (anchorIndex == -1) {
            val dx = (end.first - firstPoint.first).toDouble()
            val dy = (end.second - firstPoint.second).toDouble()
            if (hypot(dx, dy) < EPS) return null
            return buildArrow(end, atan2(dy, dx))
        }

        var accumulated = hypot(
            (touchPoints[anchorIndex].first - end.first).toDouble(),
            (touchPoints[anchorIndex].second - end.second).toDouble(),
        )
        var directionIndex = anchorIndex
        for (i in anchorIndex - 1 downTo 0) {
            accumulated += hypot(
                (touchPoints[i + 1].first - touchPoints[i].first).toDouble(),
                (touchPoints[i + 1].second - touchPoints[i].second).toDouble(),
            )
            directionIndex = i
            if (accumulated >= directionLookBackPx) break
        }

        val from = touchPoints[directionIndex]
        val dirDx = (end.first - from.first).toDouble()
        val dirDy = (end.second - from.second).toDouble()
        if (hypot(dirDx, dirDy) < EPS) return null

        return buildArrow(end, atan2(dirDy, dirDx))
    }

    private fun buildArrow(end: FloatFloatPair, baseAngle: Double): Arrow {
        val arrowLength = (pathLength * ARROW_LENGTH_RATIO).toFloat()
            .coerceIn(MIN_ARROW_LENGTH.dp, MAX_ARROW_LENGTH.dp)

        val angle1 = baseAngle + Math.PI - ARROW_ANGLE
        val angle2 = baseAngle + Math.PI + ARROW_ANGLE

        return Arrow(
            point1 = FloatFloatPair(
                end.first + (arrowLength * cos(angle1)).toFloat(),
                end.second + (arrowLength * sin(angle1)).toFloat(),
            ),
            point2 = FloatFloatPair(
                end.first + (arrowLength * cos(angle2)).toFloat(),
                end.second + (arrowLength * sin(angle2)).toFloat(),
            ),
        )
    }

    @Suppress("MagicNumber", "NoEarlyReturn")
    private fun calculateCubicBezier() {
        val n = touchPoints.size
        if (n <= BEZIER_THRESHOLD) {
            return
        }

        val s0 = touchPoints[n - 4]
        val s1 = touchPoints[n - 3]
        val s2 = touchPoints[n - 2]
        val s3 = touchPoints[n - 1]
        calculateControlPoints(s0, s1, s2, true)
        calculateControlPoints(s1, s2, s3, false)
        layer.cubicBezier(
            /* startX = */ s1.first,
            /* startY = */ s1.second,
            /* x1 = */ controlPoints[2],
            /* y1 = */ controlPoints[3],
            /* x2 = */ controlPoints[0],
            /* y2 = */ controlPoints[1],
            /* x3 = */ s2.first,
            /* y3 = */ s2.second,
        )
    }

    /**
     * https://github.com/gcacace/android-signaturepad
     */
    @Suppress("MagicNumber")
    private fun calculateControlPoints(
        s1: FloatFloatPair,
        s2: FloatFloatPair,
        s3: FloatFloatPair,
        isRight: Boolean,
    ) {
        val dx1 = s1.first - s2.first
        val dy1 = s1.second - s2.second
        val dx2 = s2.first - s3.first
        val dy2 = s2.second - s3.second

        val m1X = (s1.first + s2.first) / 2f
        val m1Y = (s1.second + s2.second) / 2f
        val m2X = (s2.first + s3.first) / 2f
        val m2Y = (s2.second + s3.second) / 2f

        val l1 = sqrt(dx1 * dx1 + dy1 * dy1)
        val l2 = sqrt(dx2 * dx2 + dy2 * dy2)

        val dxm = (m1X - m2X)
        val dym = (m1Y - m2Y)
        val sumL1L2 = l1 + l2
        val k = if (abs(sumL1L2) >= EPS) l2 / (l1 + l2) else 0f
        val cmX = m2X + dxm * k
        val cmY = m2Y + dym * k

        val tx = s2.first - cmX
        val ty = s2.second - cmY

        if (isRight) {
            controlPoints[2] = m2X + tx
            controlPoints[3] = m2Y + ty
        } else {
            controlPoints[0] = m1X + tx
            controlPoints[1] = m1Y + ty
        }
    }

    private class Arrow(
        val point1: FloatFloatPair,
        val point2: FloatFloatPair,
    )

    private companion object {
        private const val BEZIER_THRESHOLD = 3
        private const val EPS = 1e-5f
        private const val ARROW_ANGLE = Math.PI / 6

        private const val ARROW_LENGTH_RATIO = 0.20f
        private const val MIN_ARROW_LENGTH = 12f
        private const val MAX_ARROW_LENGTH = 36f
        private const val MAX_BUFFER_SIZE = 64
        private const val CONTROL_POINTS = 4
    }
}