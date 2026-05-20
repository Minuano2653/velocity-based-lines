package com.example.lines;

import android.graphics.Rect;

import com.example.lines.EditorLayer;

public abstract class BoundsEditorLayer implements EditorLayer {

    protected final Rect bounds;

    protected BoundsEditorLayer(Rect bounds) {
        this.bounds = bounds;
    }

    public boolean hitPoint(int x, int y) {
        return bounds.contains(x, y);
    }

    public void offset(int dx, int dy) {
        bounds.offset(dx, dy);
    }

}
