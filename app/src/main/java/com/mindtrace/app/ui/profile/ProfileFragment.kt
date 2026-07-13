package com.mindtrace.app.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.mindtrace.app.R
import com.mindtrace.app.ui.splash.SplashActivity
import com.mindtrace.app.utils.PrefsManager

class ProfileFragment : Fragment() {

    private val viewModel: ProfileViewModel by viewModels()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // ── Observe user info ────────────────────────────────────────────────

        viewModel.userName.observe(viewLifecycleOwner) { name ->
            view.findViewById<TextView>(R.id.tvUserName)?.text = name
            // Avatar initial
            view.findViewById<TextView>(R.id.tvAvatarInitial)?.text =
                name.firstOrNull()?.uppercase() ?: "?"
        }

        viewModel.userEmail.observe(viewLifecycleOwner) { email ->
            view.findViewById<TextView>(R.id.tvUserEmail)?.text = email
        }

        // ── Stats ────────────────────────────────────────────────────────────

        viewModel.dayStreak.observe(viewLifecycleOwner) { streak ->
            view.findViewById<TextView>(R.id.tvStatStreak)?.text = streak.toString()
        }

        viewModel.addictionScore.observe(viewLifecycleOwner) { score ->
            view.findViewById<TextView>(R.id.tvStatScore)?.text =
                if (score > 0) score.toString() else "--"
        }

        viewModel.habitCount.observe(viewLifecycleOwner) { count ->
            view.findViewById<TextView>(R.id.tvStatHabits)?.text = count.toString()
        }

        // ── Edit name ────────────────────────────────────────────────────────

        view.findViewById<LinearLayout>(R.id.btnEditName)?.setOnClickListener {
            showEditNameDialog()
        }

        // Also tap on the name itself to edit
        view.findViewById<TextView>(R.id.tvUserName)?.setOnClickListener {
            showEditNameDialog()
        }

        // ── Menu rows ────────────────────────────────────────────────────────

        view.findViewById<LinearLayout>(R.id.rowSettings)?.setOnClickListener {
            Toast.makeText(requireContext(), "Settings coming soon", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<LinearLayout>(R.id.rowNotifications)?.setOnClickListener {
            Toast.makeText(requireContext(), "Notifications coming soon", Toast.LENGTH_SHORT).show()
        }

        view.findViewById<LinearLayout>(R.id.rowPrivacy)?.setOnClickListener {
            showPrivacyDialog()
        }

        view.findViewById<LinearLayout>(R.id.rowHelp)?.setOnClickListener {
            showHelpDialog()
        }

        // ── Log Out ──────────────────────────────────────────────────────────

        view.findViewById<Button>(R.id.btnLogOut)?.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setTitle("Log Out")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Log Out") { _, _ ->
                    viewModel.signOut()
                    PrefsManager(requireContext()).setOnboardingComplete(false)
                    startActivity(
                        Intent(requireContext(), SplashActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                    )
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // ── Feedback ─────────────────────────────────────────────────────────

        viewModel.errorMsg.observe(viewLifecycleOwner) { msg ->
            if (!msg.isNullOrEmpty()) {
                Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show()
                viewModel.clearError()
            }
        }

        viewModel.updateSuccess.observe(viewLifecycleOwner) { success ->
            if (success) {
                Toast.makeText(requireContext(), "Name updated ✓", Toast.LENGTH_SHORT).show()
                viewModel.clearUpdateSuccess()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Refresh addiction score from HomeViewModel's last known value
        // by reading SharedPreferences (set by HomeFragment after each load)
        val prefs = PrefsManager(requireContext())
        val score = prefs.getLastAddictionScore()
        viewModel.updateAddictionScore(score)
    }

    // ── Dialogs ──────────────────────────────────────────────────────────────

    private fun showEditNameDialog() {
        val currentName = viewModel.userName.value ?: ""
        val editText = EditText(requireContext()).apply {
            setText(currentName)
            setTextColor(resources.getColor(R.color.text_primary, null))
            setHintTextColor(resources.getColor(R.color.text_hint, null))
            hint = "Enter your name"
            setPadding(48, 32, 48, 32)
        }

        AlertDialog.Builder(requireContext())
            .setTitle("Edit Name")
            .setView(editText)
            .setPositiveButton("Save") { _, _ ->
                viewModel.updateDisplayName(editText.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showPrivacyDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Privacy")
            .setMessage(
                "MindTrace stores your data securely in Firebase under your account.\n\n" +
                        "• Screen time data: processed locally on your device\n" +
                        "• Habit data: stored in your Firebase account\n" +
                        "• Mood entries: stored in your Firebase account\n\n" +
                        "Your data is never shared with third parties."
            )
            .setPositiveButton("Got it", null)
            .show()
    }

    private fun showHelpDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("Help & Support")
            .setMessage(
                "MindTrace — Digital Wellness Companion\n\n" +
                        "• Home: View your daily screen time and addiction score\n" +
                        "• Heatmap: See hourly usage patterns across the week\n" +
                        "• Insights: Unlock frequency and mood analysis\n" +
                        "• Habits: Build healthy digital habits with streak tracking\n\n" +
                        "For support, contact: support@mindtrace.app"
            )
            .setPositiveButton("Got it", null)
            .show()
    }
}
