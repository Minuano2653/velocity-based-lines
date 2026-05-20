package com.example.lines

import android.content.res.Resources
import android.graphics.Path
import android.graphics.RectF
import androidx.annotation.Px
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sqrt

public val resources: Resources by lazy(mode = LazyThreadSafetyMode.PUBLICATION) {
    Resources.getSystem()
}

public fun lerp(start: Float, end: Float, fraction: Float): Float = start + (end - start) * fraction

@get:Px
public inline val Int.dp: Int
    get() = (this * resources.displayMetrics.density).roundToInt()

@get:Px
public inline val Float.dp: Float
    get() = (this * resources.displayMetrics.density)

internal fun cubicX(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
    val u = 1f - t
    return u * u * u * p0 + 3f * u * u * t * p1 + 3f * u * t * t * p2 + t * t * t * p3
}

internal fun cubicDerivative(p0: Float, p1: Float, p2: Float, p3: Float, t: Float): Float {
    val u = 1f - t
    return 3f * u * u * (p1 - p0) + 6f * u * t * (p2 - p1) + 3f * t * t * (p3 - p2)
}

internal fun cubicApproxLength(
    p0x: Float, p0y: Float,
    p1x: Float, p1y: Float,
    p2x: Float, p2y: Float,
    p3x: Float, p3y: Float,
): Float {
    val chord = hypot(p3x - p0x, p3y - p0y)
    val polyline = hypot(p1x - p0x, p1y - p0y) +
            hypot(p2x - p1x, p2y - p1y) +
            hypot(p3x - p2x, p3y - p2y)
    return (chord + polyline) * 0.5f
}

internal fun appendCap(path: Path, cx: Float, cy: Float, radius: Float, fromX: Float, fromY: Float) {
    if (radius <= 0f) return
    val oval = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
    val startAngle = Math.toDegrees(atan2((fromY - cy).toDouble(), (fromX - cx).toDouble())).toFloat()
    path.arcTo(oval, startAngle, 180f, false)
}

internal fun normalize(dx: Float, dy: Float): FloatArray {
    val len = sqrt(dx * dx + dy * dy)
    return if (len < 1e-4f) floatArrayOf(1f, 0f) else floatArrayOf(dx / len, dy / len)
}
