package com.example.lines

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.widget.Button
import android.widget.Switch
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.os.BundleCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity() {

    private lateinit var controller: EditorSurfaceViewController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        val surfaceView = findViewById<EditorSurfaceViewImpl>(R.id.editor_surface)
        val clearButton = findViewById<Button>(R.id.clear_button)
        val variableWidthSwitch = findViewById<Switch>(R.id.variable_width_switch)

        controller = EditorSurfaceViewController(surfaceView)

        val background = BackgroundEditorLayer(ColorDrawable(Color.WHITE))
        controller.changeBackgroundLayer(background)

        val savedState = savedInstanceState?.let {
            BundleCompat.getParcelable(it, KEY_EDITOR_STATE, EditorState::class.java)
        }
        controller.setBoundsAndState(background, savedState)

        val variableWidth = savedInstanceState?.getBoolean(KEY_VARIABLE_WIDTH, false) ?: false
        variableWidthSwitch.isChecked = variableWidth
        controller.setVariableWidthMode(variableWidth)
        variableWidthSwitch.setOnCheckedChangeListener { _, checked ->
            controller.setVariableWidthMode(checked)
        }

        clearButton.setOnClickListener { controller.clear() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putParcelable(KEY_EDITOR_STATE, controller.getState())
        outState.putBoolean(KEY_VARIABLE_WIDTH, controller.isVariableWidthMode)
    }

    companion object {
        private const val KEY_EDITOR_STATE = "editor_state"
        private const val KEY_VARIABLE_WIDTH = "variable_width"
    }
}
