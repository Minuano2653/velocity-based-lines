package com.example.lines

import android.content.res.Resources
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

internal class PhotoEditorBackgroundControllerImpl(
    private val resources: Resources,
    private val photoEditorBackground: PhotoEditorBackground,
    private val scope: CoroutineScope,
) : PhotoEditorBackgroundController {

    private var loadJob: Job? = null

    override fun apply(
        surfaceViewController: EditorSurfaceViewController,
        editorState: EditorState?,
        shouldLayersInvalidate: Boolean,
    ) {
        loadJob = scope.launch(Dispatchers.Main, start = CoroutineStart.LAZY) {
            runCatching {
                photoEditorBackground.getBackground(resources = resources)
            }.onSuccess { background ->
                onSuccess(
                    backgroundEditorLayer = background,
                    surfaceViewController = surfaceViewController,
                    editorState = editorState,
                    shouldLayersInvalidate = shouldLayersInvalidate,
                )
            }
        }
    }

    override fun destroy() {
        loadJob?.cancel()
        loadJob = null
    }

    private fun onSuccess(
        backgroundEditorLayer: BackgroundEditorLayer,
        surfaceViewController: EditorSurfaceViewController,
        editorState: EditorState?,
        shouldLayersInvalidate: Boolean,
    ) {
        surfaceViewController.changeBackgroundLayer(backgroundEditorLayer)
        if (shouldLayersInvalidate) {
            surfaceViewController.setBoundsAndState(backgroundEditorLayer, editorState)
        }
    }
}