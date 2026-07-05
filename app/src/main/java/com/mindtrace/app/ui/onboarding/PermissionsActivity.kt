package com.mindtrace.app.ui.onboarding

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.mindtrace.app.MainActivity
import com.mindtrace.app.R
import com.mindtrace.app.utils.PrefsManager

class PermissionsActivity : AppCompatActivity() {

    private val permissions = mutableMapOf(
        "screenTime" to false,
        "notification" to false,
        "mood" to false
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_permissions)

        val permScreenTime = findViewById<LinearLayout>(R.id.permScreenTime)
        val permNotification = findViewById<LinearLayout>(R.id.permNotification)
        val permMood = findViewById<LinearLayout>(R.id.permMood)
        val btnContinue = findViewById<Button>(R.id.btnContinue)

        permScreenTime.setOnClickListener {
            permissions["screenTime"] = !permissions["screenTime"]!!
            updatePermissionUI(permScreenTime, permissions["screenTime"]!!)
            updateContinueButton(btnContinue)
        }

        permNotification.setOnClickListener {
            permissions["notification"] = !permissions["notification"]!!
            updatePermissionUI(permNotification, permissions["notification"]!!)
            updateContinueButton(btnContinue)
        }

        permMood.setOnClickListener {
            permissions["mood"] = !permissions["mood"]!!
            updatePermissionUI(permMood, permissions["mood"]!!)
            updateContinueButton(btnContinue)
        }

        btnContinue.setOnClickListener {
            // Mark onboarding as done
            PrefsManager(this).setOnboardingComplete(true)
            startActivity(Intent(this, MainActivity::class.java))
            finishAffinity()
        }
    }

    private fun updatePermissionUI(container: LinearLayout, isGranted: Boolean) {
        if (isGranted) {
            container.setBackgroundResource(R.drawable.bg_permission_item_checked)
            val iconContainer = container.getChildAt(0) as? LinearLayout
            iconContainer?.let {
                val icon = it.getChildAt(0) as? TextView
                icon?.text = "✓"
                it.setBackgroundResource(R.drawable.bg_button_gradient)
            }
        } else {
            container.setBackgroundResource(R.drawable.bg_permission_item)
            val iconContainer = container.getChildAt(0) as? LinearLayout
            iconContainer?.let {
                it.setBackgroundResource(R.drawable.bg_icon_purple)
            }
        }
    }

    private fun updateContinueButton(btn: Button) {
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            btn.setBackgroundResource(R.drawable.bg_button_gradient)
        } else {
            btn.setBackgroundResource(R.drawable.bg_button_outline)
        }
    }
}
