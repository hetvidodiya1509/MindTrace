package com.mindtrace.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.mindtrace.app.ui.heatmap.HeatmapFragment
import com.mindtrace.app.ui.home.HomeFragment
import com.mindtrace.app.ui.habits.HabitsFragment
import com.mindtrace.app.ui.insights.InsightsFragment
import com.mindtrace.app.ui.profile.ProfileFragment

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)

        // Load default fragment
        loadFragment(HomeFragment())

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_home -> loadFragment(HomeFragment())
                R.id.nav_heatmap -> loadFragment(HeatmapFragment())
                R.id.nav_insights -> loadFragment(InsightsFragment())
                R.id.nav_habits -> loadFragment(HabitsFragment())
                R.id.nav_profile -> loadFragment(ProfileFragment())
            }
            true
        }
    }

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }
}
