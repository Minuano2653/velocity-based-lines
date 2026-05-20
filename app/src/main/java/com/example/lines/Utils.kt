package com.example.lines

import android.content.res.Resources
import androidx.annotation.Px
import kotlin.math.roundToInt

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

