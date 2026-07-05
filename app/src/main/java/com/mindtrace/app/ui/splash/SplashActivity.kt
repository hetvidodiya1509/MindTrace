package com.mindtrace.app.ui.splash

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.mindtrace.app.MainActivity
import com.mindtrace.app.R
import com.mindtrace.app.ui.auth.CreateAccountActivity
import com.mindtrace.app.ui.auth.SignInActivity
import com.mindtrace.app.utils.PrefsManager

class SplashActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If already logged in → skip to main or onboarding
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser != null) {
            val onboardingDone = PrefsManager(this).isOnboardingComplete()
            if (onboardingDone) {
                startActivity(Intent(this, MainActivity::class.java))
            } else {
                startActivity(Intent(this, com.mindtrace.app.ui.onboarding.OnboardingActivity::class.java))
            }
            finish()
            return
        }

        setContentView(R.layout.activity_splash)

        findViewById<Button>(R.id.btnSignIn).setOnClickListener {
            startActivity(Intent(this, SignInActivity::class.java))
        }
        findViewById<Button>(R.id.btnCreateAccount).setOnClickListener {
            startActivity(Intent(this, CreateAccountActivity::class.java))
        }
    }
}