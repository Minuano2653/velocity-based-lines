package com.example.lines;

import static com.example.lines.UtilsKt.getDp;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.lines.EditorLayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;

public class EditorSurfaceViewImpl extends View implements EditorSurfaceView, ScaleGestureDetector.OnScaleGestureListener {

    public static final String TAG = EditorSurfaceViewImpl.class.getName();

    private List<EditorLayer> layers = new ArrayList<>();
    private ScaleGestureDetector gestureDetector;

    private Listener listener;

    private Matrix transform  = new Matrix();
    private Matrix inverseTransform = new Matrix();
    private Float lastFocusX;
    private Float lastFocusY;
    private float[] transformValues = new float[9];
    private float maxZoom = 3;
    private boolean zoomEnabled = true;
    private Rect bounds;
    private final RectF rectf = new RectF();

    private final Rect tmpBounds = new Rect();
    private final RectF tmpMapRect = new RectF();

    Path path = new Path();

    private boolean drawStickerEnabled = false;
    private boolean isNewMediaEditScreenEnabled = false;
    private final float boundsCornerRadiusPx = getDp(12f);
    private boolean wasSinglePointer = false;

    @Nullable
    private BoundingListener boundingListener;

    public EditorSurfaceViewImpl(Context context) {
        super(context);
        init();
    }

    public EditorSurfaceViewImpl(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public EditorSurfaceViewImpl(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        gestureDetector = new ScaleGestureDetector(getContext(), this);
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public void setMaxZoom(float maxZoom) {
        this.maxZoom = maxZoom;
    }

    public void setZoomEnabled(boolean enabled) {
        this.zoomEnabled = enabled;
    }

    public void setIsNewMediaEditScreenEnables(boolean isEnabled) {
        this.isNewMediaEditScreenEnabled = isEnabled;
    }

    @Override
    public void addLayer(EditorLayer layer) {
        layers.add(layer);
        invalidate();
    }

    @Override
    public void removeLayer(EditorLayer layer) {
        layers.remove(layer);
        invalidate();
    }

    void setBoundingListener(BoundingListener boundingListener) {
        this.boundingListener = boundingListener;
    }

    @Override
    public void setDrawStickerEnabled(boolean enabled) {
        if (enabled == drawStickerEnabled) {
            return;
        }
        drawStickerEnabled = enabled;
        if (boundingListener != null) {
            boundingListener.setDrawStickerEnabled(drawStickerEnabled);
        }
    }

    @Override
    public boolean isDrawStickerEnabled() {
        return drawStickerEnabled;
    }

    public List<EditorLayer> getLayers() {
        return Collections.unmodifiableList(layers);
    }

    public void changeBackgroundLayer(@NonNull BackgroundEditorLayer backgroundEditorLayer) {
        ListIterator<EditorLayer> listIterator = layers.listIterator();
        while (listIterator.hasNext()) {
            EditorLayer editorLayer = listIterator.next();
            if (editorLayer instanceof BackgroundEditorLayer) {
                listIterator.set(backgroundEditorLayer);
                invalidate();
                return;
            }
        }
        layers.add(0, backgroundEditorLayer);
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (drawStickerEnabled) {
            if (boundingListener != null && !boundingListener.isValidMotionEvent(event)) {
                if ((event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) && listener != null) {
                    listener.onTouchEvent(event);
                }
                return true;
            }
        }
        if (zoomEnabled) {
            gestureDetector.onTouchEvent(event);
        }
        int pointerCount = event.getPointerCount();
        if (listener != null && (!zoomEnabled || !gestureDetector.isInProgress())) {
            if (pointerCount == 1) {
                event.transform(inverseTransform);
                listener.onTouchEvent(event);
                wasSinglePointer = true;
            } else if (wasSinglePointer) {
                MotionEvent cancel = MotionEvent.obtain(
                        event.getDownTime(), event.getEventTime(),
                        MotionEvent.ACTION_CANCEL, 0f, 0f, 0
                );
                cancel.transform(inverseTransform);
                listener.onTouchEvent(cancel);
                cancel.recycle();
                wasSinglePointer = false;
            }
        } else if (gestureDetector.isInProgress()) {
            wasSinglePointer = false;
        }
        return true;
    }

    @Override
    public void draw(Canvas canvas) {
        super.draw(canvas);

        canvas.save();
        canvas.concat(transform);

        if (bounds != null) {
            if (isNewMediaEditScreenEnabled) {
                rectf.set(bounds);
                path.reset();
                path.addRoundRect(rectf, boundsCornerRadiusPx, boundsCornerRadiusPx, Path.Direction.CW);
                canvas.clipPath(path);
            } else {
                canvas.clipRect(bounds);
            }
        }

        for (EditorLayer layer : layers) {
            layer.draw(canvas);
        }

        canvas.restore();
    }

    @Override
    public boolean onScaleBegin(ScaleGestureDetector detector) {
        if (listener != null) {
            listener.onScaleBegin();
        }
        return true;
    }

    @Override
    public void onScaleEnd(ScaleGestureDetector detector) {
        lastFocusX = null;
        lastFocusY = null;

        Matrix correctionMatrix = getCorrectionMatrix();
        if (correctionMatrix != null) {
            transform.getValues(transformValues);
            float[] correctedValues = new float[9];
            correctionMatrix.getValues(correctedValues);
            animateTransform(transformValues, correctedValues);
        }
    }

    @Override
    public boolean onScale(ScaleGestureDetector detector) {
        float scale = detector.getScaleFactor();
        float focusX = detector.getFocusX();
        float focusY = detector.getFocusY();
        transform.postScale(scale, scale, focusX, focusY);
        if (lastFocusX != null && lastFocusY != null) {
            float focusShiftX = focusX - lastFocusX;
            float focusShiftY = focusY - lastFocusY;
            transform.postTranslate(focusShiftX, focusShiftY);
        }
        transform.invert(inverseTransform);
        lastFocusX = focusX;
        lastFocusY = focusY;
        invalidate();
        return true;
    }

    private Matrix getCorrectionMatrix() {
        Matrix result = null;

        transform.getValues(transformValues);
        float scale = transformValues[Matrix.MSCALE_X];

        if (scale < 1f) {
            result = new Matrix();
            result.setScale(1f, 1f, 0.5f, 0.5f);
            return result;
        }

        if (scale > maxZoom) {
            result = new Matrix(transform);
            float newZoom = maxZoom / scale;
            result.postScale(newZoom, newZoom, getMeasuredWidth() / 2f, getMeasuredHeight() / 2f);
        }

        if (bounds != null) {
            tmpBounds.set(bounds);
        } else {
            tmpBounds.set(0, 0, getMeasuredWidth(), getMeasuredHeight());
        }

        tmpMapRect.set(tmpBounds);

        if (result != null) {
            result.mapRect(tmpMapRect);
        } else {
            transform.mapRect(tmpMapRect);
        }

        float dx = 0f, dy = 0f;

        if (tmpMapRect.left > tmpBounds.left) {
            dx = tmpBounds.left - tmpMapRect.left;
        } else if (tmpMapRect.right < tmpBounds.right) {
            dx = tmpBounds.right - tmpMapRect.right;
        }

        if (tmpMapRect.top > tmpBounds.top) {
            dy = tmpBounds.top - tmpMapRect.top;
        } else if (tmpMapRect.bottom < tmpBounds.bottom) {
            dy = tmpBounds.bottom - tmpMapRect.bottom;
        }

        if (dx != 0f || dy != 0f) {
            if (result == null) result = new Matrix(transform);
            result.postTranslate(dx, dy);
        }

        return result;
    }
    private void animateTransform(float[] startValues, float[] endValues) {
        ValueAnimator animator = ValueAnimator.ofFloat(0, 1);
        final float[] interpolated = new float[9];
        animator.addUpdateListener(animation -> {
            Float animatedValue = (Float) animation.getAnimatedValue();
            for (int i = 0; i < 9; i++) {
                interpolated[i] = startValues[i] * (1 - animatedValue) + endValues[i] * animatedValue;
            }
            transform.setValues(interpolated);
            invalidate();
        });
        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                transform.setValues(endValues);
                transform.invert(inverseTransform);
                invalidate();
            }
        });
        animator.setDuration(150);
        animator.start();
    }

    public void setBounds(Rect bounds) {
        this.bounds = bounds;
        invalidate();
    }

    public Rect getResultBounds() {
        Rect result = bounds != null ? bounds : new Rect(0, 0, getMeasuredWidth(), getMeasuredHeight());
        if (drawStickerEnabled && boundingListener != null) {
            boundingListener.clipRect(result);
        }
        return result;
    }

    public Rect getBounds() {
        return bounds != null ? bounds : new Rect(0, 0, getMeasuredWidth(), getMeasuredHeight());
    }

    public interface Listener {

        void onTouchEvent(MotionEvent event);

        void onScaleBegin();

    }

    public interface BoundingListener {
        boolean isValidMotionEvent(@NonNull MotionEvent motionEvent);

        void setDrawStickerEnabled(boolean enabled);

        void clipRect(Rect bounds);
    }

}
