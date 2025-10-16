package com.welldone.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.widget.RemoteViews
import com.welldone.app.MainActivity
import com.welldone.app.R

/**
 * HabitWidgetProvider creates and manages the home screen widget
 * The widget displays today's habit completion progress
 * Updates automatically when habits are checked in the app
 */
class HabitWidgetProvider : AppWidgetProvider() {

    /**
     * Called when the widget needs to be updated
     * This happens when the widget is first created and when updateAppWidget is called
     */
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        // Update each widget instance
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    /**
     * Updates a specific widget instance
     * Reads habit data from SharedPreferences and displays the progress
     */
    private fun updateAppWidget(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int
    ) {
        // Create RemoteViews for the widget layout
        val views = RemoteViews(context.packageName, R.layout.widget_habit)
        
        // Load habit data from SharedPreferences
        val habitData = loadHabitData(context)
        
        // Update widget text with progress information
        views.setTextViewText(R.id.widgetDate, getCurrentDate())
        views.setTextViewText(R.id.widgetHabitCount, "${habitData.completedHabits}/${habitData.totalHabits} Habits")
        views.setTextViewText(R.id.widgetPercentage, "${habitData.percentage}%")
        
        // Set up click intent to open the app
        val intent = Intent(context, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widgetTitle, pendingIntent)
        
        // Update the widget
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    /**
     * Loads habit data from SharedPreferences
     * Calculates how many habits are completed today
     * @return HabitData object with completion statistics
     */
    private fun loadHabitData(context: Context): HabitData {
        val sharedPrefs = context.getSharedPreferences("WellDonePrefs", Context.MODE_PRIVATE)
        
        // Get habits list from JSON
        val habitsJson = sharedPrefs.getString("habits_list", null)
        
        if (habitsJson != null) {
            // Parse JSON to get habits list
            val gson = com.google.gson.Gson()
            val type = object : com.google.gson.reflect.TypeToken<List<Habit>>() {}.type
            val habits: List<Habit> = gson.fromJson(habitsJson, type) ?: emptyList()
            
            // Count completed habits
            val completedHabits = habits.count { it.isCompleted }
            val totalHabits = habits.size
            val percentage = if (totalHabits > 0) (completedHabits * 100) / totalHabits else 0
            
            return HabitData(completedHabits, totalHabits, percentage)
        } else {
            // Fallback to old system if no JSON data
            val waterComplete = sharedPrefs.getBoolean("habit_water_today", false)
            val stepsComplete = sharedPrefs.getBoolean("habit_steps_today", false)
            val meditateComplete = sharedPrefs.getBoolean("habit_meditate_today", false)
            val sleepComplete = sharedPrefs.getBoolean("habit_sleep_today", false)
            val mealsComplete = sharedPrefs.getBoolean("habit_meals_today", false)
            
            val completedHabits = listOf(
                waterComplete, stepsComplete, meditateComplete, sleepComplete, mealsComplete
            ).count { it }
            
            val totalHabits = 5
            val percentage = (completedHabits * 100) / totalHabits
            
            return HabitData(completedHabits, totalHabits, percentage)
        }
    }
    
    /**
     * Data class representing a habit (for JSON parsing)
     */
    data class Habit(
        val id: String,
        val name: String,
        val isCompleted: Boolean
    )

    /**
     * Data class to hold habit completion statistics
     */
    data class HabitData(
        val completedHabits: Int,
        val totalHabits: Int,
        val percentage: Int
    )

    companion object {
        /**
         * Updates all widget instances
         * This is called from the app when habits are changed
         * @param context The application context
         */
        fun updateWidget(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(
                android.content.ComponentName(context, HabitWidgetProvider::class.java)
            )
            
            // Update all widget instances
            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_habit)
                
                // Load habit data
                val habitData = HabitWidgetProvider().loadHabitData(context)
                
                // Update widget text
                views.setTextViewText(R.id.widgetDate, getCurrentDate())
                views.setTextViewText(R.id.widgetHabitCount, "${habitData.completedHabits}/${habitData.totalHabits} Habits")
                views.setTextViewText(R.id.widgetPercentage, "${habitData.percentage}%")
                
                // Set up click intent
                val intent = Intent(context, MainActivity::class.java)
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    0,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widgetTitle, pendingIntent)
                
                // Update the widget
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
        
        /**
         * Helper function to get current date in readable format
         * Returns: "Oct 5, 2025"
         */
        private fun getCurrentDate(): String {
            val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
            return dateFormat.format(java.util.Date())
        }
    }

    /**
     * Helper function to get current date in readable format
     * Returns: "Oct 5, 2025"
     */
    private fun getCurrentDate(): String {
        val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
        return dateFormat.format(java.util.Date())
    }
}
