package io.github.kylemit.navbar.fixture

import android.Manifest
import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Intent
import android.os.Bundle
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.TextView
import kotlin.math.abs

abstract class ImmersiveActivity : Activity() {
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            window.insetsController?.apply {
                systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                hide(WindowInsets.Type.systemBars())
            }
        }
    }
}

class FixtureActivity : ImmersiveActivity() {
    private var mapTaps = 0
    private var mapDrags = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fixture_main)

        val mapButton = findViewById<Button>(R.id.map_button)
        mapButton.text = getString(R.string.map_count, mapTaps)
        mapButton.setOnClickListener { mapButton.text = getString(R.string.map_count, ++mapTaps) }

        findViewById<View>(R.id.open_profile).setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        findViewById<View>(R.id.permission).setOnClickListener {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        findViewById<View>(R.id.pip).setOnClickListener {
            enterPictureInPictureMode(PictureInPictureParams.Builder().build())
        }

        val dragCount = findViewById<TextView>(R.id.drag_count)
        dragCount.text = getString(R.string.drag_count, mapDrags)
        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var startY = 0f
        findViewById<View>(R.id.map).setOnTouchListener { view, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> startY = event.y
                MotionEvent.ACTION_UP -> {
                    if (abs(event.y - startY) > touchSlop) {
                        dragCount.text = getString(R.string.drag_count, ++mapDrags)
                    } else {
                        view.performClick()
                    }
                }
            }
            true
        }
    }
}

class ProfileActivity : ImmersiveActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.fixture_profile)
        findViewById<View>(R.id.close_profile).setOnClickListener { finish() }
    }
}
