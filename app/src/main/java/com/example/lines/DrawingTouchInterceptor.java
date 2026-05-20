package com.example.lines;

import android.view.MotionEvent;

import com.example.lines.DrawingEditorLayer;
import com.example.lines.EditorTouchInterceptor;
import com.example.lines.PhotoEditorCommand;

import java.util.ArrayList;
import java.util.List;

public class DrawingTouchInterceptor implements EditorTouchInterceptor {

    public static final String TAG = DrawingTouchInterceptor.class.getName();

    private final DrawingEditorLayer layer;
    private final List<TouchPoint> touchPoints = new ArrayList<>();

    public DrawingTouchInterceptor(DrawingEditorLayer layer) {
        this.layer = layer;
    }

    @Override
    public void firstTouch(MotionEvent event) {
        touchPoints.add(new TouchPoint(event.getX(), event.getY()));
    }

    @Override
    public void nextTouch(MotionEvent event) {
        touchPoints.add(new TouchPoint(event.getX(), event.getY()));
        if (touchPoints.size() == 2) {
            layer.line(touchPoints.get(0).x, touchPoints.get(0).y, touchPoints.get(1).x, touchPoints.get(1).y);
        }
        if (touchPoints.size() > 3) {
            calculateCubicBezier();
            touchPoints.remove(0);
        }
    }

    private void calculateCubicBezier() {
        TouchPoint[] c1 = calculateControlPoints(this.touchPoints.get(0), this.touchPoints.get(1),
                this.touchPoints.get(2));
        TouchPoint[] c2 = calculateControlPoints(this.touchPoints.get(1), this.touchPoints.get(2),
                this.touchPoints.get(3));
        layer.cubicBezier(touchPoints.get(1).x, touchPoints.get(1).y, c1[1].x, c1[1].y, c2[0].x, c2[0].y,
                touchPoints.get(2).x, touchPoints.get(2).y);
    }

    /**
     * https://github.com/gcacace/android-signaturepad
     */
    private TouchPoint[] calculateControlPoints(TouchPoint s1, TouchPoint s2, TouchPoint s3) {
        float dx1 = s1.x - s2.x;
        float dy1 = s1.y - s2.y;
        float dx2 = s2.x - s3.x;
        float dy2 = s2.y - s3.y;

        float m1X = (s1.x + s2.x) / 2.0f;
        float m1Y = (s1.y + s2.y) / 2.0f;
        float m2X = (s2.x + s3.x) / 2.0f;
        float m2Y = (s2.y + s3.y) / 2.0f;

        float l1 = (float) Math.sqrt(dx1 * dx1 + dy1 * dy1);
        float l2 = (float) Math.sqrt(dx2 * dx2 + dy2 * dy2);

        float dxm = (m1X - m2X);
        float dym = (m1Y - m2Y);
        float k = l2 / (l1 + l2);
        if (Float.isNaN(k)) k = 0.0f;
        float cmX = m2X + dxm * k;
        float cmY = m2Y + dym * k;

        float tx = s2.x - cmX;
        float ty = s2.y - cmY;

        return new TouchPoint[] {new TouchPoint(m1X + tx, m1Y + ty), new TouchPoint(m2X + tx, m2Y + ty)};
    }

    @Override
    public PhotoEditorCommand complete() {
        return new AddLayerCommand(layer);
    }

    private static class TouchPoint {

        private final float x;
        private final float y;

        private TouchPoint(float x, float y) {
            this.x = x;
            this.y = y;
        }

    }

}
