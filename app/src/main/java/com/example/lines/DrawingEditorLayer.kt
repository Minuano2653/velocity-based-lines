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
            when (primitive.primitiveType) {
                Type.LINE -> line(
                    startX = points[0],
                    startY = points[1],
                    x1 = points[2],
                    y1 = points[3],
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

    public fun line(startX: Float, startY: Float, x1: Float, y1: Float) {
        val points = floatArrayOf(startX, startY, x1, y1)
        primitives.add(DrawingPrimitive(Type.LINE, points))
        path.moveTo(startX, startY)
        path.lineTo(x1, y1)
    }

    public fun cubicBezier(startX: Float, startY: Float, x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float) {
        val points = floatArrayOf(startX, startY, x1, y1, x2, y2, x3, y3)
        primitives.add(DrawingPrimitive(Type.CUBIC_BEZIER, points))
        path.moveTo(startX, startY)
        path.cubicTo(x1, y1, x2, y2, x3, y3)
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
        path.computeBounds(rectF, true)

        val pad = (paint.strokeWidth / 2f)
        rectF.inset(-pad, -pad)

        val rect = Rect()
        rectF.roundOut(rect)
        return rect
    }

    @Suppress("MagicNumber")
    override fun draw(canvas: Canvas) {
        canvas.drawPath(path, paint)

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
    }
}