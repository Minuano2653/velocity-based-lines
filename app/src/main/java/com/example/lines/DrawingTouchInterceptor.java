package com.example.lines;

import android.view.MotionEvent;

import com.example.lines.DrawingEditorLayer;
import com.example.lines.EditorTouchInterceptor;
import com.example.lines.PhotoEditorCommand;

import java.util.ArrayList;
import java.util.List;

public class DrawingTouchInterceptor implements EditorTouchInterceptor {

    public static final String TAG = DrawingTouchInterceptor.class.getName();

    private static final float MIN_WIDTH_RATIO = 0.7f;
    private static final float V_REF_PX_PER_MS = 1.0f;
    private static final float VELOCITY_EMA_ALPHA = 0.7f;
    private static final float WIDTH_EMA_BETA = 0.5f;

    private final DrawingEditorLayer layer;
    private final List<TouchPoint> touchPoints = new ArrayList<>();
    private final boolean variableWidth;
    private final float maxWidth;
    private final float minWidth;
    private float vSmoothed = 0f;
    private float wSmoothed;

    public DrawingTouchInterceptor(DrawingEditorLayer layer) {
        this(layer, 0f);
    }

    public DrawingTouchInterceptor(DrawingEditorLayer layer, float maxWidth) {
        this.layer = layer;
        this.variableWidth = maxWidth > 0f;
        this.maxWidth = maxWidth;
        this.minWidth = maxWidth * MIN_WIDTH_RATIO;
        this.wSmoothed = maxWidth;
    }

    @Override
    public void firstTouch(MotionEvent event) {
        touchPoints.add(new TouchPoint(event.getX(), event.getY(), event.getEventTime(), wSmoothed));
    }

    @Override
    public void nextTouch(MotionEvent event) {
        if (variableWidth) {
            TouchPoint prev = touchPoints.get(touchPoints.size() - 1);
            long t = event.getEventTime();
            long dt = Math.max(1L, t - prev.t);
            float dx = event.getX() - prev.x;
            float dy = event.getY() - prev.y;
            float vRaw = (float) Math.hypot(dx, dy) / dt;
            vSmoothed = VELOCITY_EMA_ALPHA * vRaw + (1f - VELOCITY_EMA_ALPHA) * vSmoothed;
            float frac = Math.min(1f, vSmoothed / V_REF_PX_PER_MS);
            float wRaw = UtilsKt.lerp(maxWidth, minWidth, frac);
            wSmoothed = WIDTH_EMA_BETA * wRaw + (1f - WIDTH_EMA_BETA) * wSmoothed;
            touchPoints.add(new TouchPoint(event.getX(), event.getY(), t, wSmoothed));
        } else {
            touchPoints.add(new TouchPoint(event.getX(), event.getY(), event.getEventTime(), 0f));
        }

        if (touchPoints.size() == 2) {
            TouchPoint a = touchPoints.get(0);
            TouchPoint b = touchPoints.get(1);
            float[] widths = variableWidth ? new float[] {a.width, b.width} : null;
            layer.line(a.x, a.y, b.x, b.y, widths);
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
        TouchPoint p1 = touchPoints.get(1);
        TouchPoint p2 = touchPoints.get(2);
        float[] widths = variableWidth ? new float[] {p1.width, p2.width} : null;
        layer.cubicBezier(p1.x, p1.y, c1[1].x, c1[1].y, c2[0].x, c2[0].y, p2.x, p2.y, widths);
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

        return new TouchPoint[] {new TouchPoint(m1X + tx, m1Y + ty, 0L, 0f),
                new TouchPoint(m2X + tx, m2Y + ty, 0L, 0f)};
    }

    @Override
    public PhotoEditorCommand complete() {
        return new AddLayerCommand(layer);
    }

    private static class TouchPoint {

        private final float x;
        private final float y;
        private final long t;
        private final float width;

        private TouchPoint(float x, float y, long t, float width) {
            this.x = x;
            this.y = y;
            this.t = t;
            this.width = width;
        }

    }

}
