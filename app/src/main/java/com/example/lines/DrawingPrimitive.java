package com.example.lines;

import android.os.Parcel;
import android.os.Parcelable;

import java.util.Arrays;

public class DrawingPrimitive implements Parcelable {

    public final Type primitiveType;
    public final float[] points;

    public enum Type {
        LINE, CUBIC_BEZIER, ARROW
    }

    public DrawingPrimitive(Type primitiveType, float[] points) {
        this.primitiveType = primitiveType;
        this.points = points;
    }

    protected DrawingPrimitive(Parcel in) {
        points = in.createFloatArray();
        primitiveType = Type.valueOf(in.readString());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }

        DrawingPrimitive that = (DrawingPrimitive) o;

        if (primitiveType != that.primitiveType) {
            return false;
        }
        return Arrays.equals(points, that.points);
    }

    @Override
    public int hashCode() {
        int result = primitiveType != null ? primitiveType.hashCode() : 0;
        result = 31 * result + Arrays.hashCode(points);
        return result;
    }

    public static final Creator<DrawingPrimitive> CREATOR = new Creator<DrawingPrimitive>() {
        @Override
        public DrawingPrimitive createFromParcel(Parcel in) {
            return new DrawingPrimitive(in);
        }

        @Override
        public DrawingPrimitive[] newArray(int size) {
            return new DrawingPrimitive[size];
        }
    };

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeFloatArray(points);
        dest.writeString(primitiveType.name());
    }

}
