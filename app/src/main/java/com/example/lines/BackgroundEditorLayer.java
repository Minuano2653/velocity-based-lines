package com.example.lines;

import static com.example.lines.UtilsKt.getDp;

import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.Log;

import com.example.lines.EditorLayer;

public class BackgroundEditorLayer implements EditorLayer {
    private static final String TAG = BackgroundEditorLayer.class.getName();

    final Drawable drawable;
    private final Rect cachedRect = new Rect();

    private int width;
    private int height;
    private int toolsPositionTopPx = 0;

    public BackgroundEditorLayer(Drawable drawable) {
        this.drawable = drawable;
        this.width = drawable.getIntrinsicWidth();
        this.height = drawable.getIntrinsicHeight();
    }

    public BackgroundEditorLayer(Drawable drawable, int toolsPositionTopPx) {
        this.drawable = drawable;
        this.width = drawable.getIntrinsicWidth();
        this.height = drawable.getIntrinsicHeight();
        this.toolsPositionTopPx = toolsPositionTopPx;
    }

    public void draw(Canvas canvas, Boolean includeBackground) {
        if (includeBackground) {
            drawable.setBounds(0, 0, canvas.getWidth(), canvas.getHeight());
            drawable.draw(canvas);
        } else {
            draw(canvas);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        updateDrawableBounds(canvas.getWidth(), canvas.getHeight());
        drawable.draw(canvas);
    }

    public void setSize(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    private void updateDrawableBounds(int parentWidth, int parentHeight) {
        getBounds(parentWidth, parentHeight, cachedRect);
        drawable.setBounds(cachedRect);
    }

    public void getBounds(int parentWidth, int parentHeight, Rect rect) {
        if (toolsPositionTopPx > 0) {
            getBoundsWithPaddings(parentWidth, parentHeight, rect);
            return;
        }

        int width = parentWidth;
        int height = (int) (width * (getHeight() / (float) getWidth()));
        if (height > parentHeight) {
            height = parentHeight;
            width = (int) (height * (getWidth() / (float) getHeight()));
        }
        int top = (int) ((parentHeight - height) / 2.0f);
        int left = (int) ((parentWidth - width) / 2.0f);
        rect.set(left, top, left + width, top + height);
    }

    public void getBoundsWithPaddings(int parentWidth, int parentHeight, Rect rect) {
        int paddingPx = getDp(24);

        int availableWidth = parentWidth - 2 * paddingPx;
        int availableHeight = parentHeight - toolsPositionTopPx - 2 * paddingPx;

        int contentW = getWidth();
        int contentH = getHeight();

        if (contentW == 0 || contentH == 0) {
            Log.w(TAG, "Division by zero prevented: getWidth()=" + contentW + ", getHeight()=" + contentH);
            return;
        }

        int width = availableWidth;
        int height = (int) (width * (contentH / (float) contentW));

        if (height > availableHeight) {
            height = availableHeight;
            width = (int) (height * (contentW / (float) contentH));
        }

        int left = (parentWidth - width) / 2;
        int top = paddingPx + (availableHeight - height) / 2;

        rect.set(left, top, left + width, top + height);
    }
}
