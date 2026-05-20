package com.example.lines

import android.content.res.Resources
import androidx.annotation.ColorInt
import androidx.annotation.MainThread
import androidx.core.graphics.drawable.toDrawable

internal class PhotoEditorBackground(
    @param:ColorInt private val backgroundColor: Int,
    private val toolsPositionTop: Int,
) {
    @Volatile
    private var cachedBackground: BackgroundEditorLayer? = null

    @MainThread
    fun getBackground(
        resources: Resources,
    ): BackgroundEditorLayer {

        val cachedBackground = cachedBackground
        cachedBackground?.let {
            return it
        }

        return BackgroundEditorLayer(
            backgroundColor.toDrawable(),
            toolsPositionTop
        ).also { layer ->
            this.cachedBackground = layer
        }
    }
}