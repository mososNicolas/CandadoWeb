package com.personal.candadoweb.presentation

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.window.OnBackInvokedDispatcher
import com.personal.candadoweb.R

class BlockScreenActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        fun label(value: String, size: Float, color: String) = TextView(this).apply {
            text = value
            textSize = size
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor(color))
            setPadding(48, 16, 48, 16)
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            fitsSystemWindows = true
            addView(label(getString(R.string.blocked_title), 28f, "#E0E0E0"))
            addView(label(getString(R.string.blocked_message), 16f, "#E0E0E0"))
            addView(label(intent.getStringExtra("reason").orEmpty(), 12f, "#9E9E9E"))
            addView(Button(context).apply {
                setText(R.string.go_home)
                isAllCaps = false
                setOnClickListener { goHome() }
            }, LinearLayout.LayoutParams(-2, -2))
        })
        // Android 16 ya no llama a onBackPressed.
        onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT) { goHome() }
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }
}
