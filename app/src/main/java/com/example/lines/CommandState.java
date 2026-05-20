package com.example.lines;

import android.os.Parcel;
import android.os.Parcelable;

import com.example.lines.EditorLayer;
import com.example.lines.PhotoEditorCommand;

import java.util.Map;

public class CommandState implements Parcelable {

    public CommandState(Type type, int layerId) {
        this.type = type;
        this.layerId = layerId;
    }

    public enum Type {ADD}

    public final Type type;
    public final int layerId;

    public static CommandState from(PhotoEditorCommand command, Map<EditorLayer, Integer> layerStates) {
        Type type;
        int layerId;

        if (command instanceof AddLayerCommand) {
            AddLayerCommand addLayerCommand = (AddLayerCommand) command;
            type = Type.ADD;
            Integer layer = layerStates.get(addLayerCommand.getLayer());
            if (layer != null) {
                layerId = layer;
            } else {
                return null;
            }
        } else {
            return null;
        }

        return new CommandState(type, layerId);
    }

    public static PhotoEditorCommand parse(CommandState state, Map<Integer, EditorLayer> layers) {
        switch (state.type) {
            case ADD:
                EditorLayer editorLayer = layers.get(state.layerId);
                if (editorLayer != null) {
                    return new AddLayerCommand(editorLayer);
                }
                break;
        }
        return null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        CommandState that = (CommandState) o;

        if (layerId != that.layerId) {
            return false;
        }
        return type == that.type;
    }

    @Override
    public int hashCode() {
        int result = type != null ? type.hashCode() : 0;
        result = 31 * result + layerId;
        return result;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(layerId);
        dest.writeString(type.name());
    }

    protected CommandState(Parcel in) {
        layerId = in.readInt();
        type = Type.valueOf(in.readString());
    }

    public static final Creator<CommandState> CREATOR = new Creator<CommandState>() {
        @Override
        public CommandState createFromParcel(Parcel in) {
            return new CommandState(in);
        }

        @Override
        public CommandState[] newArray(int size) {
            return new CommandState[size];
        }
    };

}
