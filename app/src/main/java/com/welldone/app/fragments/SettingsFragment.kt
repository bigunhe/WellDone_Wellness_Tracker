package com.welldone.app.fragments

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SwitchCompat
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.welldone.app.R
import com.welldone.app.utils.AlarmReceiver

/**
 * SettingsFragment displays the hydration reminder settings screen
 * Users can enable/disable reminders and set the interval
 * Uses AlarmManager to schedule notifications
 */
class SettingsFragment : Fragment() {

    // UI elements for settings
    private lateinit var reminderToggle: SwitchCompat
    private lateinit var hoursSpinner: Spinner
    private lateinit var minutesSpinner: Spinner
    private lateinit var saveButton: Button
    
    private lateinit var moodFrequencySpinner: Spinner

    // SharedPreferences for saving settings
    private lateinit var sharedPrefs: SharedPreferences
    
    // AlarmManager for scheduling notifications
    private lateinit var alarmManager: AlarmManager
    
    // Currently selected interval
    private var selectedHours: Int = 1 // Default to 1 hour
    private var selectedMinutes: Int = 0 // Default to 0 minutes
    private var selectedMoodFrequency: Int = 3 // default to 3 moods per day

    
    // Constants for SharedPreferences keys
    companion object {
        private const val PREFS_NAME = "WellDonePrefs"
        private const val KEY_REMINDER_ENABLED = "reminder_enabled"
        private const val KEY_REMINDER_INTERVAL = "reminder_interval"
        private const val ALARM_REQUEST_CODE = 12345
        private const val NOTIFICATION_PERMISSION_REQUEST_CODE = 1001
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_settings, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize SharedPreferences and AlarmManager
        sharedPrefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        alarmManager = requireContext().getSystemService(Context.ALARM_SERVICE) as AlarmManager
        
        // Find all UI elements by their IDs
        initializeViews(view)
        
        // Setup time picker spinners
        setupTimePickers()
        
        // Setup mood frequency spinner
        setupMoodFrequencySpinner()

        // Load saved settings
        loadSettings()
        
        // Setup save button listener
        setupSaveButton()
    }

    /**
     * Finds all UI elements by their IDs
     * This function connects the Kotlin variables to the XML layout elements
     */
    private fun initializeViews(view: View) {
        reminderToggle = view.findViewById(R.id.reminder_toggle)
        hoursSpinner = view.findViewById(R.id.hours_spinner)
        minutesSpinner = view.findViewById(R.id.minutes_spinner)
        saveButton = view.findViewById(R.id.save_button)
        moodFrequencySpinner = view.findViewById(R.id.mood_frequency_spinner)
    }

    /**
     * Sets up the time picker spinners for hours and minutes
     * Users can select from 0-23 hours and 0-59 minutes
     */
    private fun setupTimePickers() {
        // Setup Hours Spinner (0-23)
        val hoursOptions = (0..23).map { it.toString() }
        val hoursAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            hoursOptions
        )
        hoursAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        hoursSpinner.adapter = hoursAdapter
        
        // Setup Minutes Spinner (0-59)
        val minutesOptions = (0..59).map { it.toString() }
        val minutesAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            minutesOptions
        )
        minutesAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        minutesSpinner.adapter = minutesAdapter
        
        // Set up listeners for spinner selections
        hoursSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedHours = position
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        
        minutesSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedMinutes = position
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }

    /**
     * Sets up the save button listener
     * When clicked, it saves the settings and schedules/cancels alarms
     */
    private fun setupSaveButton() {
        saveButton.setOnClickListener {
            saveSettings()
        }
    }


        /**
     * Sets up the mood frequency spinner
     * Users can select from 1-5 moods per day or unlimited
     */
    private fun setupMoodFrequencySpinner() {
        val frequencyOptions = arrayOf(
            "1 mood per day",
            "2 moods per day", 
            "3 moods per day",
            "4 moods per day",
            "5 moods per day",
            "Unlimited"
        )
        
        val adapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            frequencyOptions
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        moodFrequencySpinner.adapter = adapter
        
        // Set up listener for spinner selection
        moodFrequencySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                selectedMoodFrequency = when (position) {
                    5 -> -1 // -1 means unlimited
                    else -> position + 1 // 0->1, 1->2, 2->3, etc.
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
    }



    /**
     * Loads saved settings from SharedPreferences
     * Restores the toggle state and time picker selections
     */
    private fun loadSettings() {
        // Load reminder enabled state
        val isEnabled = sharedPrefs.getBoolean(KEY_REMINDER_ENABLED, false)
        reminderToggle.isChecked = isEnabled
        
        // Load time settings (default to 1 hour, 0 minutes)
        selectedHours = sharedPrefs.getInt("reminder_hours", 1)
        selectedMinutes = sharedPrefs.getInt("reminder_minutes", 0)


        // Load mood frequency setting (default to 3)
        selectedMoodFrequency = sharedPrefs.getInt("mood_frequency", 3)
        
        // Set spinner to correct position
        val frequencyPosition = when (selectedMoodFrequency) {
            -1 -> 5 // Unlimited
            else -> selectedMoodFrequency - 1 // 1->0, 2->1, 3->2, etc.
        }
        moodFrequencySpinner.setSelection(frequencyPosition)
        
        // Set spinners to correct positions
        hoursSpinner.setSelection(selectedHours)
        minutesSpinner.setSelection(selectedMinutes)
    }

    /**
     * Saves the current settings to SharedPreferences
     * Also schedules or cancels alarms based on the toggle state
     */
    private fun saveSettings() {
        val isEnabled = reminderToggle.isChecked
        
        // Calculate total minutes
        val totalMinutes = (selectedHours * 60) + selectedMinutes
        
        // Validate that at least 1 minute is selected
        if (isEnabled && totalMinutes == 0) {
            Toast.makeText(requireContext(), "Please select at least 1 minute for the reminder interval", Toast.LENGTH_LONG).show()
            return
        }
        
        // Save settings to SharedPreferences
        val editor = sharedPrefs.edit()
        editor.putBoolean(KEY_REMINDER_ENABLED, isEnabled)
        editor.putInt("reminder_hours", selectedHours)
        editor.putInt("reminder_minutes", selectedMinutes)
        editor.putInt(KEY_REMINDER_INTERVAL, totalMinutes) // Keep for backward compatibility
        editor.putInt("mood_frequency", selectedMoodFrequency) // Save mood frequency setting
        editor.apply()
        
        // Handle alarm scheduling
        if (isEnabled) {
            // Check notification permission before scheduling
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(requireContext(), android.Manifest.permission.POST_NOTIFICATIONS) 
                    != PackageManager.PERMISSION_GRANTED) {
                    // Request permission
                    ActivityCompat.requestPermissions(
                        requireActivity(),
                        arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                        NOTIFICATION_PERMISSION_REQUEST_CODE
                    )
                    Toast.makeText(requireContext(), "Please grant notification permission for reminders to work.", Toast.LENGTH_LONG).show()
                    return
                }
            }
            // Schedule repeating alarm
            scheduleAlarm(totalMinutes)
        } else {
            // Cancel existing alarms
            cancelAlarm()
        }
        
        // Show success message with both settings
        val timeText = when {
            selectedHours > 0 && selectedMinutes > 0 -> "$selectedHours hour${if (selectedHours != 1) "s" else ""} and $selectedMinutes minute${if (selectedMinutes != 1) "s" else ""}"
            selectedHours > 0 -> "$selectedHours hour${if (selectedHours != 1) "s" else ""}"
            selectedMinutes > 0 -> "$selectedMinutes minute${if (selectedMinutes != 1) "s" else ""}"
            else -> "1 hour"
        }
        
        val frequencyText = when (selectedMoodFrequency) {
            -1 -> "unlimited moods per day"
            else -> "$selectedMoodFrequency mood${if (selectedMoodFrequency != 1) "s" else ""} per day"
        }
        
        Toast.makeText(requireContext(), "Settings saved! Reminder: every $timeText, Mood limit: $frequencyText", Toast.LENGTH_LONG).show()

    }

    /**
     * Schedules a repeating alarm for hydration reminders
     * @param intervalMinutes The interval between reminders in minutes
     */
    private fun scheduleAlarm(intervalMinutes: Int) {
        // Cancel any existing alarms first
        cancelAlarm()
        
        // Create intent for AlarmReceiver
        val intent = Intent(requireContext(), AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Calculate interval in milliseconds
        val intervalMillis = intervalMinutes * 60 * 1000L
        
        // Schedule repeating alarm
        alarmManager.setRepeating(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + intervalMillis, // Start after first interval
            intervalMillis,
            pendingIntent
        )
    }

    /**
     * Cancels all scheduled alarms
     * This is called when reminders are disabled
     */
    private fun cancelAlarm() {
        val intent = Intent(requireContext(), AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            requireContext(),
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        alarmManager.cancel(pendingIntent)
    }
    
    /**
     * Handle permission request result
     */
    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        
        if (requestCode == NOTIFICATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // Permission granted, schedule the alarm if reminders are enabled
                if (reminderToggle.isChecked) {
                    val totalMinutes = (selectedHours * 60) + selectedMinutes
                    scheduleAlarm(totalMinutes)
                    Toast.makeText(requireContext(), "Notification permission granted! Reminders are now active.", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(requireContext(), "Notification permission denied. Reminders won't work without permission.", Toast.LENGTH_LONG).show()
            }
        }
    }
    
}
