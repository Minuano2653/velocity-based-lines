package com.example.lines;

public interface PhotoEditorCommand {

    void run(EditorSurfaceView view);

    void undo(EditorSurfaceView view);

}
