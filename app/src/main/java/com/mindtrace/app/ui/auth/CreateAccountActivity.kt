package com.mindtrace.app.ui.auth

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.mindtrace.app.R
import com.mindtrace.app.ui.onboarding.OnboardingActivity

class CreateAccountActivity : AppCompatActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_create_account)

        val etName = findViewById<EditText>(R.id.etFullName)
        val etEmail = findViewById<EditText>(R.id.etEmail)
        val etPassword = findViewById<EditText>(R.id.etPassword)
        val etConfirm = findViewById<EditText>(R.id.etConfirmPassword)
        val btnCreate = findViewById<Button>(R.id.btnCreateAccount)
        val tvSignIn = findViewById<TextView>(R.id.tvSignIn)

        findViewById<android.widget.ImageButton>(R.id.btnBack).setOnClickListener { finish() }

        btnCreate.setOnClickListener {
            viewModel.signUp(
                etName.text.toString().trim(),
                etEmail.text.toString().trim(),
                etPassword.text.toString(),
                etConfirm.text.toString()
            )
        }

        tvSignIn.setOnClickListener {
            startActivity(Intent(this, SignInActivity::class.java))
            finish()
        }

        viewModel.authState.observe(this) { state ->
            when (state) {
                is AuthState.Loading -> btnCreate.isEnabled = false
                is AuthState.Success -> {
                    btnCreate.isEnabled = true
                    // New user → always go to onboarding
                    startActivity(Intent(this, OnboardingActivity::class.java))
                    finishAffinity()
                }
                is AuthState.Error -> {
                    btnCreate.isEnabled = true
                    Toast.makeText(this, state.message, Toast.LENGTH_LONG).show()
                }
                else -> btnCreate.isEnabled = true
            }
        }
    }
}