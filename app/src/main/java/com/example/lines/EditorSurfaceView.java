package com.example.lines;

import com.example.lines.EditorLayer;

public interface EditorSurfaceView {

    void addLayer(EditorLayer layer);

    void removeLayer(EditorLayer layer);

    void setDrawStickerEnabled(boolean enabled);

    boolean isDrawStickerEnabled();

}
