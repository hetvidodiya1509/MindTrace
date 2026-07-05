package com.mindtrace.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.mindtrace.app.MainActivity
import com.mindtrace.app.R
import com.mindtrace.app.utils.PrefsManager

class SignInActivity : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sign_in)

        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val btnSignIn = findViewById<Button>(R.id.btnSignIn)
        val tvSignUp = findViewById<TextView>(R.id.tvSignUp)
        val tvForgotPassword = findViewById<TextView>(R.id.tvForgotPassword)

        findViewById<android.widget.ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        btnSignIn.setOnClickListener {
            viewModel.signIn(etEmail.text.toString().trim(), etPassword.text.toString())
        }

        tvSignUp.setOnClickListener {
            startActivity(Intent(this, CreateAccountActivity::class.java))
        }

        tvForgotPassword.setOnClickListener {
            val email = etEmail.text.toString().trim()
            if (email.isBlank()) {
                Toast.makeText(this, "Enter your email first", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            com.google.firebase.auth.FirebaseAuth.getInstance()
                .sendPasswordResetEmail(email)
                .addOnCompleteListener {
                    if (it.isSuccessful)
                        Toast.makeText(this, "Reset email sent!", Toast.LENGTH_SHORT).show()
                    else
                        Toast.makeText(this, "Failed: ${it.exception?.message}", Toast.LENGTH_SHORT).show()
                }
        }

        // Observe auth state
        viewModel.authState.observe(this) { state ->
            when (state) {
                is AuthState.Loading -> btnSignIn.isEnabled = false
                is AuthState.Success -> {
                    btnSignIn.isEnabled = true
                    val prefs = PrefsManager(this)
                    if (prefs.isOnboardingComplete()) {
                        startActivity(Intent(this, MainActivity::class.java))
                    } else {
                        startActivity(Intent(this,
                            com.mindtrace.app.ui.onboarding.OnboardingActivity::class.java))
                    }
                    finishAffinity()
                }
                is AuthState.Error -> {
                    btnSignIn.isEnabled = true
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                else -> btnSignIn.isEnabled = true
            }
        }
    }
}