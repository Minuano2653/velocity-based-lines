package com.example.lines;

import android.view.MotionEvent;

import com.example.lines.PhotoEditorCommand;

public interface EditorTouchInterceptor {

    void firstTouch(MotionEvent event);

    void nextTouch(MotionEvent event);

    PhotoEditorCommand complete();

    default void calculate() {

    }

}
