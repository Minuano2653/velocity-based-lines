package com.example.lines

import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.view.animation.PathInterpolator
import androidx.core.animation.doOnEnd
import java.util.ArrayList
import com.example.lines.DrawingPrimitive.Type
import kotlin.math.roundToInt

public class DrawingEditorLayer(color: Int, width: Float) : EditorLayer {
    public val primitives: MutableList<DrawingPrimitive> = ArrayList()

    private val path = Path()
    private val paint = Paint().apply {
        setColor(color)
        strokeWidth = width
        isAntiAlias = true
        isDither = true
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val fillPaint = Paint().apply {
        setColor(color)
        isAntiAlias = true
        isDither = true
        style = Paint.Style.FILL
    }

    private val outlinePath = Path()
    private val leftXs = ArrayList<Float>(64)
    private val leftYs = ArrayList<Float>(64)
    private val rightXs = ArrayList<Float>(64)
    private val rightYs = ArrayList<Float>(64)
    private var startCapX = 0f
    private var startCapY = 0f
    private var startCapRadius = 0f
    private var endCapX = 0f
    private var endCapY = 0f
    private var endCapRadius = 0f
    private var hasOutlineStart = false
    private var variableWidth = false

    private var arrowProgress = 1f
    private var arrowAnimator: ValueAnimator? = null

    private var invalidateCallback: Runnable? = null

    private val pathInterpolator = PathInterpolator(CONTROL_X1, 0.00f, 0.00f, 1.00f)

    public constructor(
        color: Int,
        width: Float,
        primitives: MutableList<DrawingPrimitive>,
    ) : this(color, width) {
        for (primitive in primitives) {
            val points = primitive.points
            val widths = primitive.widths
            when (primitive.primitiveType) {
                Type.LINE -> line(
                    startX = points[0],
                    startY = points[1],
                    x1 = points[2],
                    y1 = points[3],
                    widths = widths,
                )
                Type.CUBIC_BEZIER -> cubicBezier(
                    startX = points[0],
                    startY = points[1],
                    x1 = points[2],
                    y1 = points[3],
                    x2 = points[4],
                    y2 = points[5],
                    x3 = points[6],
                    y3 = points[7],
                    widths = widths,
                )
                Type.ARROW -> arrow(
                    startX = points[0],
                    startY = points[1],
                    arrowX1 = points[2],
                    arrowY1 = points[3],
                    arrowX2 = points[4],
                    arrowY2 = points[5],
                    animated = false,
                )
            }
        }
    }

    @JvmOverloads
    public fun line(startX: Float, startY: Float, x1: Float, y1: Float, widths: FloatArray? = null) {
        val points = floatArrayOf(startX, startY, x1, y1)
        primitives.add(DrawingPrimitive(Type.LINE, points, widths))
        if (widths != null) {
            variableWidth = true
            addRibbonLine(startX, startY, x1, y1, widths[0], widths[1])
            rebuildOutline()
        } else {
            path.moveTo(startX, startY)
            path.lineTo(x1, y1)
        }
    }

    @JvmOverloads
    public fun cubicBezier(
        startX: Float, startY: Float,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        widths: FloatArray? = null,
    ) {
        val points = floatArrayOf(startX, startY, x1, y1, x2, y2, x3, y3)
        primitives.add(DrawingPrimitive(Type.CUBIC_BEZIER, points, widths))
        if (widths != null) {
            variableWidth = true
            addRibbonCubic(startX, startY, x1, y1, x2, y2, x3, y3, widths[0], widths[1])
            rebuildOutline()
        } else {
            path.moveTo(startX, startY)
            path.cubicTo(x1, y1, x2, y2, x3, y3)
        }
    }

    private fun addRibbonLine(
        x0: Float, y0: Float,
        x1: Float, y1: Float,
        w0: Float, w1: Float,
    ) {
        val tangent = normalize(x1 - x0, y1 - y0)
        val nx = -tangent[1]
        val ny = tangent[0]
        if (!hasOutlineStart) {
            startCapX = x0
            startCapY = y0
            startCapRadius = w0 * 0.5f
            val r0 = w0 * 0.5f
            leftXs.add(x0 + nx * r0); leftYs.add(y0 + ny * r0)
            rightXs.add(x0 - nx * r0); rightYs.add(y0 - ny * r0)
            hasOutlineStart = true
        }
        val r1 = w1 * 0.5f
        leftXs.add(x1 + nx * r1); leftYs.add(y1 + ny * r1)
        rightXs.add(x1 - nx * r1); rightYs.add(y1 - ny * r1)
        endCapX = x1
        endCapY = y1
        endCapRadius = r1
    }

    private fun addRibbonCubic(
        p0x: Float, p0y: Float,
        p1x: Float, p1y: Float,
        p2x: Float, p2y: Float,
        p3x: Float, p3y: Float,
        w0: Float, w1: Float,
    ) {
        val len = cubicApproxLength(p0x, p0y, p1x, p1y, p2x, p2y, p3x, p3y)
        val n = (len / SUBDIV_LEN_PX).roundToInt().coerceIn(SUBDIV_MIN, SUBDIV_MAX)

        if (!hasOutlineStart) {
            val tx0 = cubicDerivative(p0x, p1x, p2x, p3x, 0f)
            val ty0 = cubicDerivative(p0y, p1y, p2y, p3y, 0f)
            val tan = normalize(tx0, ty0)
            val nx = -tan[1]
            val ny = tan[0]
            val r0 = w0 * 0.5f
            startCapX = p0x
            startCapY = p0y
            startCapRadius = r0
            leftXs.add(p0x + nx * r0); leftYs.add(p0y + ny * r0)
            rightXs.add(p0x - nx * r0); rightYs.add(p0y - ny * r0)
            hasOutlineStart = true
        }

        for (i in 1..n) {
            val t = i.toFloat() / n
            val px = cubicX(p0x, p1x, p2x, p3x, t)
            val py = cubicX(p0y, p1y, p2y, p3y, t)
            val tx = cubicDerivative(p0x, p1x, p2x, p3x, t)
            val ty = cubicDerivative(p0y, p1y, p2y, p3y, t)
            val tan = normalize(tx, ty)
            val nx = -tan[1]
            val ny = tan[0]
            val r = lerp(w0, w1, t) * 0.5f
            leftXs.add(px + nx * r); leftYs.add(py + ny * r)
            rightXs.add(px - nx * r); rightYs.add(py - ny * r)
        }

        endCapX = p3x
        endCapY = p3y
        endCapRadius = w1 * 0.5f
    }

    private fun rebuildOutline() {
        outlinePath.reset()
        val n = leftXs.size
        if (n == 0) return
        outlinePath.moveTo(leftXs[0], leftYs[0])
        for (i in 1 until n) {
            outlinePath.lineTo(leftXs[i], leftYs[i])
        }
        appendCap(outlinePath, endCapX, endCapY, endCapRadius, leftXs[n - 1], leftYs[n - 1])
        for (i in n - 1 downTo 0) {
            outlinePath.lineTo(rightXs[i], rightYs[i])
        }
        appendCap(outlinePath, startCapX, startCapY, startCapRadius, rightXs[0], rightYs[0])
        outlinePath.close()
    }

    public fun arrow(
        startX: Float,
        startY: Float,
        arrowX1: Float,
        arrowY1: Float,
        arrowX2: Float,
        arrowY2: Float,
        animated: Boolean,
    ) {
        val points = floatArrayOf(startX, startY, arrowX1, arrowY1, arrowX2, arrowY2)
        primitives.add(DrawingPrimitive(DrawingPrimitive.Type.ARROW, points))
        if (!animated) {
            arrowCap(points)
            return
        }
        animateArrowCap()
    }

    @Suppress("MagicNumber")
    private fun arrowCap(points: FloatArray) {
        path.moveTo(points[0], points[1])
        path.lineTo(points[2], points[3])
        path.moveTo(points[0], points[1])
        path.lineTo(points[4], points[5])
    }

    private fun animateArrowCap() {
        if (arrowAnimator?.isRunning == true) {
            arrowAnimator?.cancel()
        }
        arrowProgress = 0f

        val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = ARROW_ANIMATION_DURATION
            interpolator = pathInterpolator
            addUpdateListener { animation ->
                arrowProgress = animation.animatedValue as Float
                invalidateCallback?.run()
            }
            doOnEnd {
                primitives.lastOrNull()?.let {
                    arrowCap(it.points)
                }
                arrowAnimator = null
            }
        }

        arrowAnimator = animator
        animator.start()
    }

    public fun setInvalidateCallback(cb: Runnable?) {
        this.invalidateCallback = cb
    }

    public fun getDrawingBounds(): Rect {
        val rectF = RectF()
        if (variableWidth) {
            outlinePath.computeBounds(rectF, true)
        } else {
            path.computeBounds(rectF, true)
            val pad = (paint.strokeWidth / 2f)
            rectF.inset(-pad, -pad)
        }
        val rect = Rect()
        rectF.roundOut(rect)
        return rect
    }

    @Suppress("MagicNumber")
    override fun draw(canvas: Canvas) {
        if (variableWidth) {
            canvas.drawPath(outlinePath, fillPaint)
        } else {
            canvas.drawPath(path, paint)
        }

        if (arrowAnimator != null && arrowAnimator?.isRunning == true) {
            val pts = primitives.last().points
            val t = arrowProgress
            val x1 = lerp(pts[0], pts[2], t)
            val y1 = lerp(pts[1], pts[3], t)
            val x2 = lerp(pts[0], pts[4], t)
            val y2 = lerp(pts[1], pts[5], t)
            canvas.drawLine(pts[0], pts[1], x1, y1, paint)
            canvas.drawLine(pts[0], pts[1], x2, y2, paint)
        }
    }

    public fun getColor(): Int {
        return paint.color
    }

    public fun getWidth(): Float {
        return paint.strokeWidth
    }

    private companion object {
        private const val ARROW_ANIMATION_DURATION = 333L
        private const val CONTROL_X1 = 0.40f
        private const val SUBDIV_LEN_PX = 4f
        private const val SUBDIV_MIN = 8
        private const val SUBDIV_MAX = 24
    }
}
