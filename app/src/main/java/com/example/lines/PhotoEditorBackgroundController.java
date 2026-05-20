package com.example.lines;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

public interface PhotoEditorBackgroundController {
    void apply(@NonNull EditorSurfaceViewController surfaceViewController, @Nullable EditorState editorState,
               boolean shouldLayersInvalidate);

    void destroy();
}
