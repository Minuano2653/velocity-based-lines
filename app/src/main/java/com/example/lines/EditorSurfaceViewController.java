package com.example.lines;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Rect;
import android.view.MotionEvent;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.lines.ArrowDrawingTouchInterceptor;
import com.example.lines.DrawingEditorLayer;
import com.example.lines.EditorLayer;
import com.example.lines.EditorSurfaceViewImpl;
import com.example.lines.EditorTouchInterceptor;
import com.example.lines.MoveTouchInterceptor;
import com.example.lines.PhotoEditorCommand;

import java.util.ArrayList;
import java.util.List;

public class EditorSurfaceViewController implements EditorSurfaceViewImpl.Listener {

    private final EditorSurfaceViewImpl editorView;
    @Nullable
    private Listener listener;
    private EditorTouchInterceptor currentTouchInterceptor;
    private final List<PhotoEditorCommand> commands = new ArrayList<>();
    private final List<PhotoEditorCommand> redoCommands = new ArrayList<>();
    private int color = Color.RED;
    private float lineWidth = 24;
    private boolean hasChanges = true;
    private boolean isLineMode = true;
    private boolean isStoriesMode = false;
    private boolean isControlsVisible = true;
    private boolean variableWidthMode = false;

    public EditorSurfaceViewController(EditorSurfaceViewImpl editorView) {
        this.editorView = editorView;
        this.editorView.setListener(this);
    }

    public EditorSurfaceViewController(EditorSurfaceViewImpl editorView, boolean isStoriesMode) {
        this.editorView = editorView;
        this.editorView.setListener(this);
        this.isStoriesMode = isStoriesMode;
    }

    public interface Listener {
        void onStateChanged(boolean canRedo, boolean canUndo, boolean canClear, boolean doneEnabled, boolean controlsVisible);

        void onUserInteract();
    }

    public void setListener(@Nullable Listener listener) {
        this.listener = listener;
    }

    public void setLineMode(boolean isLineMode) {
        this.isLineMode = isLineMode;
    }

    public void setVariableWidthMode(boolean enabled) {
        this.variableWidthMode = enabled;
    }

    public boolean isVariableWidthMode() {
        return variableWidthMode;
    }

    @Override
    public void onTouchEvent(MotionEvent event) {
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            if (isStoriesMode) isControlsVisible = false;
            BoundsEditorLayer existingLayer = findExistingLayer((int) event.getX(), (int) event.getY());
            if (existingLayer != null) {
                processExistingLayerFirstTouch(existingLayer, event);
            } else {
                DrawingEditorLayer layer = new DrawingEditorLayer(color, lineWidth);
                if (isLineMode) {
                    if (variableWidthMode) {
                        currentTouchInterceptor = new DrawingTouchInterceptor(layer, lineWidth);
                    } else {
                        currentTouchInterceptor = new DrawingTouchInterceptor(layer);
                    }
                } else {
                    currentTouchInterceptor = new ArrowDrawingTouchInterceptor(layer);
                }
                currentTouchInterceptor.firstTouch(event);
                editorView.addLayer(layer);
                layer.setInvalidateCallback(editorView::invalidate);
            }
            if (listener != null) {
                listener.onUserInteract();
            }
            notifyStateChanged();
        } else if (event.getAction() == MotionEvent.ACTION_UP) {
            if (isStoriesMode) isControlsVisible = true;
            if (currentTouchInterceptor != null) {
                currentTouchInterceptor.nextTouch(event);
            }
            completeTouchEvent();
        } else if (event.getAction() == MotionEvent.ACTION_CANCEL) {
            if (isStoriesMode) isControlsVisible = true;
            completeTouchEvent();
        } else if (event.getAction() == MotionEvent.ACTION_MOVE) {
            if (currentTouchInterceptor != null) {
                currentTouchInterceptor.nextTouch(event);
            }
        }
        editorView.invalidate();
    }

    @Override
    public void onScaleBegin() {
        if (currentTouchInterceptor != null) {
            PhotoEditorCommand command = currentTouchInterceptor.complete();
            command.undo(editorView);
        }
        currentTouchInterceptor = null;
    }

    public void undo() {
        if (commands.isEmpty()) {
            return;
        }
        PhotoEditorCommand command = commands.get(commands.size() - 1);
        command.undo(editorView);
        commands.remove(command);
        redoCommands.add(command);
        editorView.invalidate();
        notifyStateChanged();
    }

    public void redo() {
        if (redoCommands.isEmpty()) {
            return;
        }
        PhotoEditorCommand command = redoCommands.get(redoCommands.size() - 1);
        command.run(editorView);
        redoCommands.remove(command);
        commands.add(command);
        editorView.invalidate();
        notifyStateChanged();
    }

    public @Nullable Bitmap flush(int bitmapWidth, int bitmapHeight, boolean includeBackground, boolean newFlushEnabled) {
        if (bitmapWidth == 0 || bitmapHeight == 0) {
            return null;
        }

        Bitmap bitmap = Bitmap.createBitmap(bitmapWidth, bitmapHeight, Bitmap.Config.ARGB_8888);
        Rect bounds = editorView.getResultBounds();
        Canvas canvas = new Canvas(bitmap);

        if (newFlushEnabled) {
            // snapshot, чтобы избежать ConcurrentModificationException
            List<EditorLayer> layersSnapshot = new ArrayList<>(editorView.getLayers());

            for (EditorLayer layer : layersSnapshot) {
                if (layer instanceof BackgroundEditorLayer) {
                    if (includeBackground) {
                        ((BackgroundEditorLayer) layer).draw(canvas, true);
                    }
                    canvas.scale(bitmapWidth / (float) bounds.width(), bitmapHeight / (float) bounds.height());
                    canvas.translate(-bounds.left, -bounds.top);
                    continue;
                }
                layer.draw(canvas);
            }
        } else {
            for (EditorLayer layer : editorView.getLayers()) {
                if (layer instanceof BackgroundEditorLayer) {
                    if(includeBackground) {
                        BackgroundEditorLayer editorLayer = (BackgroundEditorLayer) layer;
                        editorLayer.draw(canvas, true);
                    }
                    canvas.scale(bitmapWidth / (float) bounds.width(), bitmapHeight / (float) bounds.height());
                    canvas.translate(-bounds.left, -bounds.top);
                    continue;
                }
                layer.draw(canvas);
            }
        }
        return bitmap;
    }

    public void addLayer(EditorLayer layer, boolean addToHistory) {
        editorView.addLayer(layer);
        if (addToHistory) {
            commands.add(new AddLayerCommand(layer));
            redoCommands.clear();
        }
        notifyStateChanged();
    }

    public void changeBackgroundLayer(@NonNull BackgroundEditorLayer backgroundEditorLayer) {
        editorView.changeBackgroundLayer(backgroundEditorLayer);
        notifyStateChanged();
    }

    private void completeTouchEvent() {
        if (currentTouchInterceptor != null) {
            PhotoEditorCommand command = currentTouchInterceptor.complete();
            EditorLayer lastLayer = editorView.getLayers().get(editorView.getLayers().size() - 1);
            if (lastLayer instanceof DrawingEditorLayer) {
                Rect drawingBounds = ((DrawingEditorLayer) lastLayer).getDrawingBounds();
                Rect imageBounds = editorView.getBounds();
                if (!Rect.intersects(drawingBounds, imageBounds)) {
                    editorView.removeLayer(lastLayer);
                    currentTouchInterceptor = null;
                    return;
                }
            }
            redoCommands.clear();
            commands.add(command);
        }
        currentTouchInterceptor = null;
        hasChanges = true;
        notifyStateChanged();
    }

    private BoundsEditorLayer findExistingLayer(int x, int y) {
        List<EditorLayer> layers = editorView.getLayers();
        for (int i = layers.size() - 1; i >= 0; i--) {
            EditorLayer editorLayer = layers.get(i);
            if (!(editorLayer instanceof BoundsEditorLayer)) {
                continue;
            }
            BoundsEditorLayer boundsEditorLayer = (BoundsEditorLayer) editorLayer;
            if (boundsEditorLayer.hitPoint(x, y)) {
                return boundsEditorLayer;
            }
        }
        return null;
    }

    private void processExistingLayerFirstTouch(BoundsEditorLayer layer, MotionEvent event) {
        currentTouchInterceptor = new MoveTouchInterceptor(layer);
        currentTouchInterceptor.firstTouch(event);
    }

    public void clear() {
        List<EditorLayer> layers = editorView.getLayers();
        for (int i = layers.size() - 1; i >= 0; i--) {
            EditorLayer layer = layers.get(i);
            if (!(layer instanceof BackgroundEditorLayer)) {
                editorView.removeLayer(layer);
            }
        }
        commands.clear();
        redoCommands.clear();
        notifyStateChanged();
    }

    public void setLineWidth(float lineWidth) {
        this.lineWidth = lineWidth;
    }

    public void setColor(int color) {
        this.color = color;
    }

    public void setBoundsAndState(BackgroundEditorLayer layer, EditorState state) {
        editorView.post(() -> {
            Rect clipRect = new Rect();
            boolean drawStickerEnabled = state != null && state.drawStickerEnabled;
            if (drawStickerEnabled) {
                layer.setSize(editorView.getWidth(), editorView.getHeight());
            } else if (layer.getWidth() == -1 && layer.getHeight() == -1) {
                if (state != null) {
                    layer.setSize(state.bounds.width(), state.bounds.height());
                } else {
                    layer.setSize(editorView.getWidth(), editorView.getMeasuredHeight());
                }
            }
            layer.getBounds(editorView.getMeasuredWidth(), editorView.getMeasuredHeight(), clipRect);
            editorView.setBounds(clipRect);
            if (state != null) {
                setState(state);
            }
            notifyStateChanged();
        });
    }

    private void setState(EditorState state) {
        EditorState.ParseResult editorState = EditorState.parse(state, getBounds());

        for (EditorLayer layer : editorState.layers) {
            editorView.addLayer(layer);
        }
        commands.addAll(editorState.commands);

        editorView.setDrawStickerEnabled(state.drawStickerEnabled);
    }

    public Rect getBounds() {
        return editorView.getBounds();
    }

    public EditorState getState() {
        return EditorState.from(editorView.getLayers(), commands, getBounds(), editorView.isDrawStickerEnabled());
    }

    private void notifyStateChanged() {
        if (listener != null) {
            listener.onStateChanged(!redoCommands.isEmpty(), !commands.isEmpty(), !commands.isEmpty(), hasChanges, isControlsVisible);
        }
    }

    public boolean hasChanges() {
        return editorView.getLayers().size() > 1;
    }

    public void setDrawStickerEnabled(boolean enabled) {
        editorView.setDrawStickerEnabled(enabled);
    }

}
