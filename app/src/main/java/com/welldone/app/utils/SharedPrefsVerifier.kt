package com.welldone.app.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log

/**
 * Utility class to verify SharedPreferences are working correctly
 * Used for debugging and demonstration during viva
 * 
 * This class provides functions to:
 * - Print all saved data to Logcat
 * - Verify data integrity
 * - Clear all data for testing
 */
object SharedPrefsVerifier {
    
    private const val TAG = "SharedPrefsVerifier"
    private const val PREFS_NAME = "WellDonePrefs"
    
    /**
     * Prints all saved data to Logcat
     * Useful for verifying data persistence
     * 
     * To view: Open Logcat in Android Studio and filter by "SharedPrefsVerifier"
     */
    fun printAllData(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        
        Log.d(TAG, "========== SHAREDPREFERENCES DATA ==========")
        
        // Print all key-value pairs
        val allEntries = prefs.all
        for ((key, value) in allEntries) {
            Log.d(TAG, "$key = $value")
        }
        
        Log.d(TAG, "==========================================")
        
        // Print specific statistics
        Log.d(TAG, "Total keys: ${allEntries.size}")
        Log.d(TAG, "Habits list size: ${prefs.getString("habits_list", "[]")?.length ?: 0} characters")
        Log.d(TAG, "Mood entries size: ${prefs.getString("mood_entries", "[]")?.length ?: 0} characters")
        Log.d(TAG, "Last saved date: ${prefs.getString("last_saved_date", "none")}")
        Log.d(TAG, "Reminder enabled: ${prefs.getBoolean("reminder_enabled", false)}")
        Log.d(TAG, "==========================================")
    }
    
    /**
     * Verifies that key data exists and is valid
     * Returns true if all checks pass
     */
    fun verifyDataIntegrity(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var allChecksPass = true
        
        Log.d(TAG, "========== DATA INTEGRITY CHECK ==========")
        
        // Check 1: Habits list exists
        val habitsList = prefs.getString("habits_list", null)
        if (habitsList != null) {
            Log.d(TAG, "✓ Habits list exists")
        } else {
            Log.e(TAG, "✗ Habits list is missing!")
            allChecksPass = false
        }
        
        // Check 2: Mood entries exists
        val moodEntries = prefs.getString("mood_entries", null)
        if (moodEntries != null) {
            Log.d(TAG, "✓ Mood entries exists")
        } else {
            Log.d(TAG, "⚠ Mood entries not yet created (may be first run)")
        }
        
        // Check 3: Date is valid format
        val lastDate = prefs.getString("last_saved_date", null)
        if (lastDate != null && lastDate.isNotEmpty()) {
            Log.d(TAG, "✓ Last saved date is valid: $lastDate")
        } else {
            Log.e(TAG, "✗ Last saved date is missing!")
            allChecksPass = false
        }
        
        // Check 4: Reminder settings exist
        if (prefs.contains("reminder_enabled")) {
            Log.d(TAG, "✓ Reminder settings exist")
        } else {
            Log.d(TAG, "⚠ Reminder settings not configured yet")
        }
        
        Log.d(TAG, "==========================================")
        Log.d(TAG, if (allChecksPass) "✓ All checks passed!" else "✗ Some checks failed")
        
        return allChecksPass
    }
    
    /**
     * Clears all data (useful for testing fresh state)
     * USE CAREFULLY - this deletes everything!
     */
    fun clearAllData(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        Log.d(TAG, "⚠ All SharedPreferences data cleared!")
    }
    
    /**
     * Gets a summary of all stored data
     * Returns a formatted string for display
     */
    fun getDataSummary(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val allEntries = prefs.all
        
        val summary = StringBuilder()
        summary.append("📊 Data Summary:\n")
        summary.append("Total keys: ${allEntries.size}\n\n")
        
        // Habits summary
        val habitsJson = prefs.getString("habits_list", "[]")
        if (habitsJson != null && habitsJson != "[]") {
            summary.append("✅ Habits: ${habitsJson.length} characters\n")
        } else {
            summary.append("❌ Habits: No data\n")
        }
        
        // Moods summary
        val moodsJson = prefs.getString("mood_entries", "[]")
        if (moodsJson != null && moodsJson != "[]") {
            summary.append("✅ Moods: ${moodsJson.length} characters\n")
        } else {
            summary.append("❌ Moods: No data\n")
        }
        
        // Settings summary
        val reminderEnabled = prefs.getBoolean("reminder_enabled", false)
        val reminderInterval = prefs.getInt("reminder_interval", 60)
        summary.append("⚙️ Reminders: ${if (reminderEnabled) "ON" else "OFF"} (${reminderInterval}min)\n")
        
        // Date summary
        val lastDate = prefs.getString("last_saved_date", "Never")
        summary.append("📅 Last saved: $lastDate\n")
        
        return summary.toString()
    }
}
