package com.example.lines;

import com.example.lines.EditorLayer;
import com.example.lines.EditorSurfaceView;
import com.example.lines.PhotoEditorCommand;

public class AddLayerCommand implements PhotoEditorCommand {

    private final EditorLayer layer;

    public AddLayerCommand(EditorLayer layer) {
        this.layer = layer;
    }

    @Override
    public void run(EditorSurfaceView view) {
        view.addLayer(layer);
    }

    @Override
    public void undo(EditorSurfaceView view) {
        view.removeLayer(layer);
    }

    public EditorLayer getLayer() {
        return layer;
    }

}
