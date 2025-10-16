package com.welldone.app.fragments

import android.app.AlertDialog
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.*
import androidx.fragment.app.Fragment
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.welldone.app.R
import com.welldone.app.MainActivity
import com.welldone.app.widget.HabitWidgetProvider
import java.text.SimpleDateFormat
import java.util.*

/**
 * Fragment for managing daily habits
 * Allows users to:
 * - Create new habits
 * - Mark habits as complete/incomplete
 * - Edit habit names
 * - Delete habits
 * 
 * SHAREDPREFERENCES USAGE IN THIS FILE:
 * 
 * Keys Used:
 * - "habits_list" (String/JSON) - Stores list of all habits
 * - "last_saved_date" (String) - Stores date for reset check
 * 
 * Data Persistence:
 * - Habits are saved immediately when checked/unchecked
 * - New habits are saved when created
 * - Edited habits are saved when updated
 * - Data persists across app restarts
 * - Data resets daily (habits unchecked at midnight)
 * 
 * Testing:
 * 1. Add/edit/delete habits → Close app → Reopen → Verify changes saved
 * 2. Check habits → Close app → Reopen → Verify checkboxes still checked
 * 3. Change device date → Reopen app → Verify habits reset
 */
class HabitsFragment : Fragment() {

    // UI Components
    private lateinit var habitsContainer: LinearLayout
    private lateinit var addHabitButton: Button
    private lateinit var progressText: TextView
    private lateinit var dateText: TextView
    private lateinit var viewHistoryButton: Button
    
    
    // Data Storage
    private lateinit var sharedPrefs: SharedPreferences
    private var habitsList = mutableListOf<Habit>()
    
    // Gson for JSON serialization
    private val gson = Gson()

    /**
     * Data class representing a single habit
     * @param id - unique identifier (timestamp when created)
     * @param name - habit name (e.g., "Drink water")
     * @param isCompleted - whether completed today
     */
    data class Habit(
        val id: String,              // Unique ID (timestamp)
        var name: String,            // Habit name
        var isCompleted: Boolean = false  // Today's completion status
    )
    
    /**
     * Data class for storing daily habit completion records
     */
    data class DailyHabitRecord(
        val date: String,            // Date in "MMM d, yyyy" format
        val completedHabits: Int,    // Number of completed habits
        val totalHabits: Int,        // Total number of habits
        val percentage: Int          // Completion percentage
    )
    
    // Constants for SharedPreferences keys
    companion object {
        private const val PREFS_NAME = "WellDonePrefs"
        private const val KEY_HABITS_LIST = "habits_list"
        private const val KEY_LAST_DATE = "last_saved_date"
        private const val KEY_HABIT_HISTORY = "habit_history"
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_habits, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize SharedPreferences
        sharedPrefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        
        // Find UI elements
        habitsContainer = view.findViewById(R.id.habitsContainer)
        addHabitButton = view.findViewById(R.id.addHabitButton)
        progressText = view.findViewById(R.id.progressText)
        dateText = view.findViewById(R.id.dateText)
        viewHistoryButton = view.findViewById(R.id.viewHistoryButton)
        
        
        // Display current date
        dateText.text = "Today: ${getCurrentDate()}"
        
        // Load saved habits or create default ones
        loadHabits()
        
        // Check if we need to reset habits for new day
        checkDateReset()
        
        // Display habits on screen
        displayHabits()
        
        // Setup add button
        addHabitButton.setOnClickListener {
            showAddHabitDialog()
        }
        
        // Setup history button
        viewHistoryButton.setOnClickListener {
            showHabitHistoryDialog()
        }
        
    }

    /**
     * Loads habits from SharedPreferences
     * If no habits exist, creates default 5 habits
     */
    private fun loadHabits() {
        // Get saved habits JSON string
        val habitsJson = sharedPrefs.getString(KEY_HABITS_LIST, null)
        
        if (habitsJson != null) {
            // Parse JSON to list of Habit objects
            val type = object : TypeToken<MutableList<Habit>>() {}.type
            habitsList = gson.fromJson(habitsJson, type)
        } else {
            // Create default habits if none exist
            habitsList = mutableListOf(
                Habit(id = "1", name = "Drink 8 glasses of water"),
                Habit(id = "2", name = "Walk 5000 steps"),
                Habit(id = "3", name = "Meditate for 10 minutes"),
                Habit(id = "4", name = "Get 8 hours of sleep"),
                Habit(id = "5", name = "Eat 3 healthy meals")
            )
            saveHabits()
        }
    }

    /**
     * Saves habits list to SharedPreferences as JSON
     */
    private fun saveHabits() {
        val habitsJson = gson.toJson(habitsList)
        sharedPrefs.edit().putString(KEY_HABITS_LIST, habitsJson).apply()
        
        // Also save current date
        sharedPrefs.edit().putString(KEY_LAST_DATE, getCurrentDate()).apply()
        
        // Save today's completion record to history
        saveTodayToHistory()
        
        // Update widget on home screen
        HabitWidgetProvider.updateWidget(requireContext())
    }

    /**
     * Displays all habits in the UI
     * Creates a CheckBox for each habit
     */
    private fun displayHabits() {
        // Clear existing views
        habitsContainer.removeAllViews()
        
        if (habitsList.isEmpty()) {
            // Show empty state
            val emptyText = TextView(requireContext())
            emptyText.text = "No habits yet!\nTap 'Add New Habit' to get started 🌱"
            emptyText.textSize = 16f
            emptyText.gravity = android.view.Gravity.CENTER
            emptyText.setTextColor(resources.getColor(android.R.color.darker_gray, null))
            emptyText.setPadding(32, 64, 32, 64)
            habitsContainer.addView(emptyText)
            return
        }
        
        // Create a CheckBox for each habit
        for (habit in habitsList) {
            val habitView = createHabitView(habit)
            habitsContainer.addView(habitView)
        }
        
        // Update progress display
        updateProgress()
    }

    /**
     * Creates a single habit view (CheckBox with long-press menu)
     */
    private fun createHabitView(habit: Habit): View {
        // Create horizontal layout for habit row
        val habitRow = LinearLayout(requireContext())
        habitRow.orientation = LinearLayout.HORIZONTAL
        val rowLayoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        rowLayoutParams.setMargins(16, 8, 16, 8)
        habitRow.layoutParams = rowLayoutParams
        habitRow.setPadding(16, 16, 16, 16)
        habitRow.setBackgroundColor(resources.getColor(android.R.color.white, null))
        
        // Create CheckBox
        val checkBox = CheckBox(requireContext())
        checkBox.text = habit.name
        checkBox.textSize = 16f
        checkBox.isChecked = habit.isCompleted
        checkBox.setTextColor(resources.getColor(android.R.color.black, null))
        
        // Set proper layout parameters for CheckBox
        val checkBoxLayoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        checkBox.layoutParams = checkBoxLayoutParams
        
        // Handle checkbox clicks (mark complete/incomplete)
        checkBox.setOnCheckedChangeListener { _, isChecked ->
            habit.isCompleted = isChecked
            saveHabits()
            updateProgress()
        }
        
        // Handle long-press (show edit/delete menu)
        checkBox.setOnLongClickListener {
            showHabitOptionsMenu(habit)
            true
        }
        
        habitRow.addView(checkBox)
        return habitRow
    }

    /**
     * Shows dialog to add a new habit
     */
    private fun showAddHabitDialog() {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Add New Habit")
        
        // Create input field
        val input = EditText(requireContext())
        input.hint = "Enter habit name"
        input.setPadding(50, 30, 50, 30)
        builder.setView(input)
        
        // Add button
        builder.setPositiveButton("Add") { dialog, _ ->
            val habitName = input.text.toString().trim()
            
            if (habitName.isNotEmpty()) {
                // Create new habit with unique ID (current timestamp)
                val newHabit = Habit(
                    id = System.currentTimeMillis().toString(),
                    name = habitName,
                    isCompleted = false
                )
                
                // Add to list
                habitsList.add(newHabit)
                
                // Save and refresh display
                saveHabits()
                displayHabits()
                
                Toast.makeText(context, "Habit added!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Please enter a habit name", Toast.LENGTH_SHORT).show()
            }
            
            dialog.dismiss()
        }
        
        // Cancel button
        builder.setNegativeButton("Cancel") { dialog, _ ->
            dialog.dismiss()
        }
        
        builder.show()
    }

    /**
     * Shows edit/delete options menu when user long-presses a habit
     */
    private fun showHabitOptionsMenu(habit: Habit) {
        val options = arrayOf("Edit Name", "Delete Habit", "Cancel")
        
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Habit Options")
        builder.setItems(options) { dialog, which ->
            when (which) {
                0 -> showEditHabitDialog(habit)  // Edit
                1 -> showDeleteConfirmation(habit)  // Delete
                2 -> dialog.dismiss()  // Cancel
            }
        }
        builder.show()
    }

    /**
     * Shows dialog to edit habit name
     */
    private fun showEditHabitDialog(habit: Habit) {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Edit Habit")
        
        // Create input field with current name
        val input = EditText(requireContext())
        input.setText(habit.name)
        input.setSelection(habit.name.length)  // Move cursor to end
        input.setPadding(50, 30, 50, 30)
        builder.setView(input)
        
        // Save button
        builder.setPositiveButton("Save") { dialog, _ ->
            val newName = input.text.toString().trim()
            
            if (newName.isNotEmpty()) {
                // Update habit name
                habit.name = newName
                
                // Save and refresh display
                saveHabits()
                displayHabits()
                
                Toast.makeText(context, "Habit updated!", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "Name cannot be empty", Toast.LENGTH_SHORT).show()
            }
            
            dialog.dismiss()
        }
        
        // Cancel button
        builder.setNegativeButton("Cancel") { dialog, _ ->
            dialog.dismiss()
        }
        
        builder.show()
    }

    /**
     * Shows confirmation dialog before deleting habit
     */
    private fun showDeleteConfirmation(habit: Habit) {
        val builder = AlertDialog.Builder(requireContext())
        builder.setTitle("Delete Habit")
        builder.setMessage("Are you sure you want to delete '${habit.name}'?")
        
        // Delete button
        builder.setPositiveButton("Delete") { dialog, _ ->
            // Remove habit from list
            habitsList.remove(habit)
            
            // Save and refresh display
            saveHabits()
            displayHabits()
            
            Toast.makeText(context, "Habit deleted", Toast.LENGTH_SHORT).show()
            dialog.dismiss()
        }
        
        // Cancel button
        builder.setNegativeButton("Cancel") { dialog, _ ->
            dialog.dismiss()
        }
        
        builder.show()
    }

    /**
     * Updates the progress text at bottom
     * Shows: "3/5 habits completed (60%)"
     */
    private fun updateProgress() {
        val completed = habitsList.count { it.isCompleted }
        val total = habitsList.size
        
        val percentage = if (total > 0) {
            (completed * 100) / total
        } else {
            0
        }
        
        progressText.text = "Progress: $completed/$total habits completed ($percentage%)"
    }

    /**
     * Checks if date has changed
     * If new day, resets all habits to incomplete
     */
    private fun checkDateReset() {
        val currentDate = getCurrentDate()
        val savedDate = sharedPrefs.getString(KEY_LAST_DATE, "")
        
        if (savedDate != currentDate) {
            // New day! Reset all habits
            for (habit in habitsList) {
                habit.isCompleted = false
            }
            saveHabits()
        }
    }

    /**
     * Gets current date in format: "Oct 5, 2025"
     */
    private fun getCurrentDate(): String {
        val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return dateFormat.format(Date())
    }

    /**
     * Saves today's completion record to history
     */
    private fun saveTodayToHistory() {
        val currentDate = getCurrentDate()
        val completed = habitsList.count { it.isCompleted }
        val total = habitsList.size
        val percentage = if (total > 0) (completed * 100) / total else 0
        
        val todayRecord = DailyHabitRecord(currentDate, completed, total, percentage)
        
        // Load existing history
        val historyJson = sharedPrefs.getString(KEY_HABIT_HISTORY, null)
        val historyList: MutableList<DailyHabitRecord> = if (historyJson != null) {
            val type = object : TypeToken<MutableList<DailyHabitRecord>>() {}.type
            gson.fromJson(historyJson, type) ?: mutableListOf()
        } else {
            mutableListOf()
        }
        
        // Remove today's record if it exists (update it)
        historyList.removeAll { record -> record.date == currentDate }
        
        // Add today's record
        historyList.add(todayRecord)
        
        // Keep only last 7 days
        if (historyList.size > 7) {
            historyList.removeAt(0)
        }
        
        // Save updated history
        val updatedHistoryJson = gson.toJson(historyList)
        sharedPrefs.edit().putString(KEY_HABIT_HISTORY, updatedHistoryJson).apply()
    }
    
    /**
     * Shows habit history dialog with last 7 days
     */
    private fun showHabitHistoryDialog() {
        val historyJson = sharedPrefs.getString(KEY_HABIT_HISTORY, null)
        val historyList: List<DailyHabitRecord> = if (historyJson != null) {
            val type = object : TypeToken<List<DailyHabitRecord>>() {}.type
            gson.fromJson(historyJson, type) ?: emptyList()
        } else {
            emptyList()
        }
        
        if (historyList.isEmpty()) {
            AlertDialog.Builder(requireContext())
                .setTitle("📊 Habit History")
                .setMessage("No history available yet.\nStart tracking habits to see your progress!")
                .setPositiveButton("OK", null)
                .show()
            return
        }
        
        // Build history message
        val historyMessage = StringBuilder("Habit History (Last 7 Days):\n\n")
        historyList.sortedByDescending { record -> record.date }.forEach { record ->
            val emoji = when {
                record.percentage >= 80 -> "🟢"
                record.percentage >= 60 -> "🟡"
                record.percentage >= 40 -> "🟠"
                else -> "🔴"
            }
            historyMessage.append("$emoji ${record.date}: ${record.completedHabits}/${record.totalHabits} habits (${record.percentage}%)\n")
        }
        
        AlertDialog.Builder(requireContext())
            .setTitle("📊 Habit History")
            .setMessage(historyMessage.toString())
            .setPositiveButton("OK", null)
            .show()
    }
}
