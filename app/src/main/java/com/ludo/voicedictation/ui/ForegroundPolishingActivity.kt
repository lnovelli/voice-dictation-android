package com.ludo.voicedictation.ui

import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton

/** A real, focused foreground Activity; it intentionally never receives transcript content. */
class ForegroundPolishingActivity : AppCompatActivity() {
    private lateinit var token: String
    private var accepted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val candidate = ForegroundPolishingBridge.token(intent)
        if (candidate == null || !ForegroundPolishingBridge.attach(this, candidate)) {
            finish()
            return
        }
        token = candidate
        accepted = true
        setContentView(buildContent())
    }

    override fun onResume() {
        super.onResume()
        if (accepted) ForegroundPolishingBridge.resumed(this, token)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (accepted) ForegroundPolishingBridge.focusChanged(this, token, hasFocus)
    }

    override fun onStop() {
        if (accepted) ForegroundPolishingBridge.stopped(this, token)
        super.onStop()
    }

    override fun onDestroy() {
        if (accepted) ForegroundPolishingBridge.stopped(this, token)
        super.onDestroy()
    }

    private fun buildContent(): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.CENTER
        layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT
        )
        val pad = (24 * resources.displayMetrics.density).toInt()
        setPadding(pad, pad, pad, pad)
        addView(TextView(this@ForegroundPolishingActivity).apply {
            text = "Polishing transcript…"
            textSize = 20f
            setTypeface(typeface, Typeface.BOLD)
            gravity = Gravity.CENTER
        })
        addView(ProgressBar(this@ForegroundPolishingActivity).apply {
            contentDescription = "Polishing in progress"
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = (20 * resources.displayMetrics.density).toInt() })
        addView(MaterialButton(this@ForegroundPolishingActivity).apply {
            text = getString(android.R.string.cancel)
            setOnClickListener { ForegroundPolishingBridge.cancelFromUser(this@ForegroundPolishingActivity, token) }
        }, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = (28 * resources.displayMetrics.density).toInt() })
    }
}
