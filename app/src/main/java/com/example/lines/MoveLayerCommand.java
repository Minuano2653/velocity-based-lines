package com.example.lines;

import com.example.lines.PhotoEditorCommand;

public class MoveLayerCommand implements PhotoEditorCommand {

    private final BoundsEditorLayer layer;
    private final int dx;
    private final int dy;

    public MoveLayerCommand(BoundsEditorLayer layer, int dx, int dy) {
        this.layer = layer;
        this.dx = dx;
        this.dy = dy;
    }

    @Override
    public void run(EditorSurfaceView view) {
        layer.offset(dx, dy);
    }

    @Override
    public void undo(EditorSurfaceView view) {
        layer.offset(-dx, -dy);
    }

}
