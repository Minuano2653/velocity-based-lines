package com.example.lines;

import android.graphics.Rect;
import android.os.Parcel;
import android.os.Parcelable;

import com.example.lines.DrawingEditorLayer;
import com.example.lines.EditorLayer;

import java.util.AbstractMap;
import java.util.List;
import java.util.Map;

public class LayerState implements Parcelable {

    public enum Type {DRAWING}

    public final int id;
    public final Type type;
    public final int color;
    public final float width;
    public final List<DrawingPrimitive> drawingPrimitives;

    public LayerState(int id, Type type, int color, float width, List<DrawingPrimitive> drawingPrimitives) {
        this.id = id;
        this.type = type;
        this.color = color;
        this.width = width;
        this.drawingPrimitives = drawingPrimitives;
    }

    public static LayerState from(EditorLayer layer, int id) {
        int color;
        float width;
        Type type;
        List<DrawingPrimitive> drawingPrimitives;

        if (layer instanceof DrawingEditorLayer drawingEditorLayer) {
            type = Type.DRAWING;
            color = drawingEditorLayer.getColor();
            width = drawingEditorLayer.getWidth();
            drawingPrimitives = drawingEditorLayer.getPrimitives();
        } else {
            return null;
        }
        return new LayerState(id, type, color, width, drawingPrimitives);
    }

    public static Map.Entry<Integer, EditorLayer> parse(LayerState state, Rect stateBounds, Rect newBounds) {
        switch (state.type) {
            case DRAWING:
                transformPoints(state.drawingPrimitives, stateBounds, newBounds);
                float scaledWidth = state.width * (newBounds.width() / (float) stateBounds.width());
                DrawingEditorLayer drawingEditorLayer = new DrawingEditorLayer(state.color, scaledWidth,
                        state.drawingPrimitives);
                return new AbstractMap.SimpleEntry<>(state.id, drawingEditorLayer);
        }
        return null;
    }

    protected static void transformPoints(List<DrawingPrimitive> drawingPrimitives, Rect stateBounds, Rect newBounds) {
        float scaleX = newBounds.width() / (float) stateBounds.width();
        float scaleY = newBounds.height() / (float) stateBounds.height();
        float scaleW = Math.min(scaleX, scaleY);
        for (DrawingPrimitive primitive : drawingPrimitives) {
            float[] points = primitive.points;
            if (points != null) {
                for (int i = 0; i < points.length; i++) {
                    if (i % 2 == 0) {
                        points[i] -= stateBounds.left;
                        points[i] *= scaleX;
                        points[i] += newBounds.left;
                    } else {
                        points[i] -= stateBounds.top;
                        points[i] *= scaleY;
                        points[i] += newBounds.top;
                    }
                }
            }
            float[] widths = primitive.widths;
            if (widths != null) {
                for (int i = 0; i < widths.length; i++) {
                    widths[i] *= scaleW;
                }
            }
        }
    }

    protected LayerState(Parcel in) {
        type = Type.valueOf(in.readString());
        id = in.readInt();
        color = in.readInt();
        width = in.readFloat();
        drawingPrimitives = in.createTypedArrayList(DrawingPrimitive.CREATOR);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        LayerState that = (LayerState) o;

        if (id != that.id) {
            return false;
        }
        if (color != that.color) {
            return false;
        }
        if (Float.compare(that.width, width) != 0) {
            return false;
        }
        if (type != that.type) {
            return false;
        }
        return drawingPrimitives != null ? drawingPrimitives.equals(that.drawingPrimitives) :
                that.drawingPrimitives == null;
    }

    @Override
    public int hashCode() {
        int result = id;
        result = 31 * result + (type != null ? type.hashCode() : 0);
        result = 31 * result + color;
        result = 31 * result + (width != +0.0f ? Float.floatToIntBits(width) : 0);
        result = 31 * result + (drawingPrimitives != null ? drawingPrimitives.hashCode() : 0);
        return result;
    }

    public static final Creator<LayerState> CREATOR = new Creator<LayerState>() {
        @Override
        public LayerState createFromParcel(Parcel in) {
            return new LayerState(in);
        }

        @Override
        public LayerState[] newArray(int size) {
            return new LayerState[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(type.name());
        dest.writeInt(id);
        dest.writeInt(color);
        dest.writeFloat(width);
        dest.writeTypedList(drawingPrimitives);
    }

}
