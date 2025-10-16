package com.welldone.app

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.welldone.app.fragments.HabitsFragment
import com.welldone.app.fragments.MoodFragment
import com.welldone.app.fragments.SettingsFragment

/**
 * MainActivity serves as the main container for the WellDone app
 * It handles bottom navigation between the three main screens:
 * - HabitsFragment: Daily habit tracker
 * - MoodFragment: Mood journal with emoji selector
 * - SettingsFragment: Hydration reminder settings
 */
class MainActivity : AppCompatActivity() {

    // Bottom navigation view for switching between fragments
    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        // Initialize bottom navigation
        setupBottomNavigation()
        
        // Load the default fragment (HabitsFragment) when app starts
        if (savedInstanceState == null) {
            loadFragment(HabitsFragment())
        }
    }

    /**
     * Sets up the bottom navigation bar
     * This function configures the navigation menu and handles item selection
     */
    private fun setupBottomNavigation() {
        bottomNav = findViewById(R.id.bottom_navigation)
        
        // Set up listener for navigation item clicks
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_habits -> {
                    // Load HabitsFragment when habits tab is selected
                    loadFragment(HabitsFragment())
                    true
                }
                R.id.nav_mood -> {
                    // Load MoodFragment when mood tab is selected
                    loadFragment(MoodFragment())
                    true
                }
                R.id.nav_settings -> {
                    // Load SettingsFragment when settings tab is selected
                    loadFragment(SettingsFragment())
                    true
                }
                else -> false
            }
        }
    }

    /**
     * Loads a fragment into the main container
     * This function replaces the current fragment with the selected one
     * @param fragment The fragment to display
     */
    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragment_container, fragment)
            .commit()
    }
    
    /**
     * Navigate to Mood fragment from other fragments
     */
    fun navigateToMood() {
        // Update bottom navigation
        bottomNav.selectedItemId = R.id.nav_mood
    }

    /**
     * Navigate to Settings fragment from other fragments
     */
    fun navigateToSettings() {
        // Update bottom navigation
        bottomNav.selectedItemId = R.id.nav_settings
    }

    /**
     * Navigate to Habits fragment from other fragments
     */
    fun navigateToHabits() {
        // Update bottom navigation
        bottomNav.selectedItemId = R.id.nav_habits
    }
}
