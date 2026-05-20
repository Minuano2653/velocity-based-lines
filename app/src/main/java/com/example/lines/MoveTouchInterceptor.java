package com.example.lines;

import android.view.MotionEvent;

import com.example.lines.PhotoEditorCommand;

public class MoveTouchInterceptor implements EditorTouchInterceptor {

    private final BoundsEditorLayer layer;

    private float startX;
    private float startY;
    private float prevX;
    private float prevY;

    public MoveTouchInterceptor(BoundsEditorLayer layer) {
        this.layer = layer;
    }

    @Override
    public void firstTouch(MotionEvent event) {
        startX = prevX = event.getX();
        startY = prevY = event.getY();
    }

    @Override
    public void nextTouch(MotionEvent event) {
        float dx = event.getX() - prevX;
        float dy = event.getY() - prevY;
        layer.offset((int) dx, (int) dy);
        prevX = event.getX();
        prevY = event.getY();
    }

    @Override
    public PhotoEditorCommand complete() {
        return new MoveLayerCommand(layer,(int) (prevX - startX),(int) (prevY - startY));
    }

}
