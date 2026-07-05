package com.mindtrace.app.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import androidx.fragment.app.Fragment
import com.mindtrace.app.R
import com.mindtrace.app.ui.splash.SplashActivity
import com.mindtrace.app.utils.PrefsManager

class ProfileFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)

        view.findViewById<Button>(R.id.btnLogOut)?.setOnClickListener {
            com.google.firebase.auth.FirebaseAuth.getInstance().signOut()
            PrefsManager(requireContext()).setOnboardingComplete(false)
            startActivity(Intent(requireContext(),
                com.mindtrace.app.ui.splash.SplashActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
        }
        return view
    }
}
