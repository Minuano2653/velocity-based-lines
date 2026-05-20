package com.example.lines;

import android.graphics.Rect;
import android.os.Parcel;
import android.os.Parcelable;

import com.example.lines.EditorLayer;
import com.example.lines.LayerState;
import com.example.lines.PhotoEditorCommand;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class EditorState implements Parcelable {

    public final List<LayerState> layers;
    public final List<CommandState> commands;
    public final Rect bounds;
    public final boolean drawStickerEnabled;

    public EditorState(List<LayerState> layers, List<CommandState> commands, Rect bounds, boolean drawStickerEnabled) {
        this.layers = layers;
        this.commands = commands;
        this.bounds = bounds;
        this.drawStickerEnabled = drawStickerEnabled;
    }

    public boolean isEmpty() {
        return layers.isEmpty();
    }

    public static EditorState from(List<EditorLayer> layers, List<PhotoEditorCommand> commands, Rect bounds,
                                   boolean drawStickerEnabled) {
        List<LayerState> layerStates = new ArrayList<>();
        Map<EditorLayer, Integer> layerIdsMap = new HashMap<>();
        int layerId = 1;
        for (EditorLayer layer : layers) {
            LayerState layerState = LayerState.from(layer, layerId);
            if (layerState != null) {
                layerStates.add(layerState);
                layerIdsMap.put(layer, layerId);
                layerId++;
            }
        }

        List<CommandState> commandStates = new ArrayList<>();
        for (PhotoEditorCommand command : commands) {
            CommandState commandState = CommandState.from(command, layerIdsMap);
            if (commandState != null) {
                commandStates.add(commandState);
            }
        }

        return new EditorState(layerStates, commandStates, bounds, drawStickerEnabled);
    }

    public static ParseResult parse(EditorState state, Rect newBounds) {
        List<EditorLayer> layers = new ArrayList<>();
        Map<Integer, EditorLayer> editorLayerMap = new HashMap<>();

        for (LayerState layerState : state.layers) {
            Map.Entry<Integer, EditorLayer> editorLayerEntry = LayerState.parse(layerState, state.bounds, newBounds);
            if (editorLayerEntry != null) {
                layers.add(editorLayerEntry.getValue());
                editorLayerMap.put(editorLayerEntry.getKey(), editorLayerEntry.getValue());
            }
        }

        List<PhotoEditorCommand> commands = new ArrayList<>();
        for (CommandState commandState : state.commands) {
            PhotoEditorCommand editorCommand = CommandState.parse(commandState, editorLayerMap);
            if (editorCommand != null) {
                commands.add(editorCommand);
            }
        }

        return new ParseResult(layers, commands);
    }

    protected EditorState(Parcel in) {
        layers = in.createTypedArrayList(LayerState.CREATOR);
        commands = in.createTypedArrayList(CommandState.CREATOR);
        bounds = in.readParcelable(Rect.class.getClassLoader());
        drawStickerEnabled = in.readInt() == 1;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        EditorState that = (EditorState) o;

        if (layers != null ? !layers.equals(that.layers) : that.layers != null) {
            return false;
        }
        if (commands != null ? !commands.equals(that.commands) : that.commands != null) {
            return false;
        }
        if (drawStickerEnabled != that.drawStickerEnabled) {
            return false;
        }
        return bounds != null ? bounds.equals(that.bounds) : that.bounds == null;
    }

    @Override
    public int hashCode() {
        int result = layers != null ? layers.hashCode() : 0;
        result = 31 * result + (commands != null ? commands.hashCode() : 0);
        result = 31 * result + (bounds != null ? bounds.hashCode() : 0);
        result = 31 * result + Boolean.valueOf(drawStickerEnabled).hashCode();
        return result;
    }

    public static final Creator<EditorState> CREATOR = new Creator<EditorState>() {
        @Override
        public EditorState createFromParcel(Parcel in) {
            return new EditorState(in);
        }

        @Override
        public EditorState[] newArray(int size) {
            return new EditorState[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeTypedList(layers);
        dest.writeTypedList(commands);
        dest.writeParcelable(bounds, 0);
        dest.writeInt(drawStickerEnabled ? 1 : 0);
    }

    public static class ParseResult {

        public final List<EditorLayer> layers;
        public final List<PhotoEditorCommand> commands;

        public ParseResult(List<EditorLayer> layers, List<PhotoEditorCommand> commands) {
            this.layers = layers;
            this.commands = commands;
        }

    }

}
