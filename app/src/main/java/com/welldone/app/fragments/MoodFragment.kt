package com.welldone.app.fragments

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.welldone.app.R
import java.text.SimpleDateFormat
import java.util.*

/**
 * MoodFragment displays the mood journal screen
 * Users can select their current mood using emoji buttons
 * Past moods are displayed in a scrollable list
 */
class MoodFragment : Fragment() {

    // UI elements for mood selection and display
    private lateinit var dateTimeTextView: TextView
    private lateinit var saveMoodButton: Button
    
    // Insight views
    private lateinit var streakText: TextView
    private lateinit var streakSubtitle: TextView
    private lateinit var streakEmoji: TextView
    private lateinit var moodStatsContainer: LinearLayout
    private lateinit var insightText: TextView
    
    // Calendar view elements
    private lateinit var calendarContainer: LinearLayout
    
    // Emoji buttons for mood selection
    private lateinit var sadButton: Button
    private lateinit var worriedButton: Button
    private lateinit var neutralButton: Button
    private lateinit var goodButton: Button
    private lateinit var happyButton: Button
    
    // Currently selected mood
    private var selectedEmoji: String = ""
    private var selectedLabel: String = ""
    
    // SharedPreferences for saving mood data
    private lateinit var sharedPrefs: SharedPreferences
    
    // Gson for JSON serialization
    private val gson = Gson()
    
    // Constants for SharedPreferences keys
    companion object {
        private const val PREFS_NAME = "WellDonePrefs"
        private const val KEY_MOOD_ENTRIES = "mood_entries"
        private const val MIN_TIME_BETWEEN_MOODS = 2 * 60 * 60 * 1000L // 2 hours in milliseconds
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Inflate the layout for this fragment
        return inflater.inflate(R.layout.fragment_mood, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        // Initialize SharedPreferences
        sharedPrefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        
        // Find all UI elements by their IDs
        initializeViews(view)
        
        // Setup emoji button listeners
        setupEmojiButtons()
        
        // Setup save button listener
        setupSaveButton()
        
        // Update date/time display
        updateDateTimeDisplay()
        
        // Load and display past moods in calendar view
        displayCalendarView()
        
        // Generate and display insights
        updateMoodInsights()
    }

    /**
     * Finds all UI elements by their IDs
     * This function connects the Kotlin variables to the XML layout elements
     */
    private fun initializeViews(view: View) {
        dateTimeTextView = view.findViewById(R.id.date_time_text_view)
        saveMoodButton = view.findViewById(R.id.save_mood_button)
        
        // Initialize insight views
        streakText = view.findViewById(R.id.streak_text)
        streakSubtitle = view.findViewById(R.id.streak_subtitle)
        streakEmoji = view.findViewById(R.id.streak_emoji)
        moodStatsContainer = view.findViewById(R.id.mood_stats_container)
        insightText = view.findViewById(R.id.insight_text)
        
        // Initialize calendar view elements
        calendarContainer = view.findViewById(R.id.calendarContainer)
        
        sadButton = view.findViewById(R.id.sad_button)
        worriedButton = view.findViewById(R.id.worried_button)
        neutralButton = view.findViewById(R.id.neutral_button)
        goodButton = view.findViewById(R.id.good_button)
        happyButton = view.findViewById(R.id.happy_button)
    }

    /**
     * Sets up listeners for all emoji buttons
     * When an emoji is clicked, it becomes selected and others are deselected
     */
    private fun setupEmojiButtons() {
        sadButton.setOnClickListener { selectMood("😢", getString(R.string.mood_sad)) }
        worriedButton.setOnClickListener { selectMood("😟", getString(R.string.mood_worried)) }
        neutralButton.setOnClickListener { selectMood("😐", getString(R.string.mood_neutral)) }
        goodButton.setOnClickListener { selectMood("🙂", getString(R.string.mood_good)) }
        happyButton.setOnClickListener { selectMood("😄", getString(R.string.mood_happy)) }
    }

    /**
     * Selects a mood and updates the UI
     * @param emoji The emoji character for the selected mood
     * @param label The text label for the selected mood
     */
    private fun selectMood(emoji: String, label: String) {
        // Clear previous selection
        clearSelection()
        
        // Set new selection
        selectedEmoji = emoji
        selectedLabel = label
        
        // Highlight the selected button
        when (emoji) {
            "😢" -> sadButton.setBackgroundResource(R.drawable.selected_mood_background)
            "😟" -> worriedButton.setBackgroundResource(R.drawable.selected_mood_background)
            "😐" -> neutralButton.setBackgroundResource(R.drawable.selected_mood_background)
            "🙂" -> goodButton.setBackgroundResource(R.drawable.selected_mood_background)
            "😄" -> happyButton.setBackgroundResource(R.drawable.selected_mood_background)
        }
        
        // Enable save button
        saveMoodButton.isEnabled = true
    }

    /**
     * Clears the visual selection of all emoji buttons
     * This is called before selecting a new mood
     */
    private fun clearSelection() {
        sadButton.setBackgroundResource(R.drawable.mood_button_background)
        worriedButton.setBackgroundResource(R.drawable.mood_button_background)
        neutralButton.setBackgroundResource(R.drawable.mood_button_background)
        goodButton.setBackgroundResource(R.drawable.mood_button_background)
        happyButton.setBackgroundResource(R.drawable.mood_button_background)
    }

    /**
     * Sets up the save button listener
     * When clicked, it saves the selected mood and adds it to the history
     */
    private fun setupSaveButton() {
        saveMoodButton.setOnClickListener {
            if (selectedEmoji.isNotEmpty()) {
                saveMood()
            }
        }
    }

    /**
     * Saves the selected mood to SharedPreferences
     * Creates a new mood entry with current timestamp and adds it to the list
     */
    private fun saveMood() {
        
        // Check if user can log another mood today
        if (!canLogMoodToday()) {
            val sharedPrefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val maxMoodsPerDay = sharedPrefs.getInt("mood_frequency", 3)
            val message = if (maxMoodsPerDay == -1) {
                "You can log unlimited moods per day!"
            } else {
                "You can only log $maxMoodsPerDay mood${if (maxMoodsPerDay != 1) "s" else ""} per day. Try again tomorrow!"
            }
            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
            return
        }
        
        // Check if enough time has passed since last mood
        if (!enoughTimePassed()) {
            Toast.makeText(requireContext(), "Please wait 2 hours between mood entries", Toast.LENGTH_LONG).show()
            return
        }
        
        val currentTime = getCurrentDateTime()
        val moodEntry = MoodEntry(selectedEmoji, selectedLabel, currentTime)
        
        // Load existing moods
        val existingMoods = loadMoodsFromPrefs()
        
        // Add new mood to the beginning of the list (newest first)
        val updatedMoods = mutableListOf<MoodEntry>()
        updatedMoods.add(moodEntry)
        updatedMoods.addAll(existingMoods)
        
        // Limit to 50 most recent moods to save space
        val limitedMoods = updatedMoods.take(50)
        
        // Save to SharedPreferences as JSON
        val json = gson.toJson(limitedMoods)
        sharedPrefs.edit().putString(KEY_MOOD_ENTRIES, json).apply()
        
        // Update the calendar view
        displayCalendarView()
        
        // Update insights with new data
        updateMoodInsights()
        
        // Clear selection
        clearSelection()
        selectedEmoji = ""
        selectedLabel = ""
        saveMoodButton.isEnabled = false
        
        // Show success message
        Toast.makeText(requireContext(), "Mood saved! 😊", Toast.LENGTH_SHORT).show()
    }


    /**
     * Loads mood entries from SharedPreferences
     * @return List of MoodEntry objects, or empty list if none exist
     */
    private fun loadMoodsFromPrefs(): List<MoodEntry> {
        val json = sharedPrefs.getString(KEY_MOOD_ENTRIES, "")
        return if (json.isNullOrEmpty()) {
            emptyList()
        } else {
            try {
                val type = object : TypeToken<List<MoodEntry>>() {}.type
                gson.fromJson(json, type) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        }
    }


    /**
     * Updates the date and time display
     * Shows current date and time in a readable format
     */
    private fun updateDateTimeDisplay() {
        val currentTime = getCurrentDateTime()
        dateTimeTextView.text = currentTime
    }

    /**
     * Gets the current date and time formatted for display
     * @return Formatted string like "Oct 5, 2025 | 2:30 PM"
     */
    private fun getCurrentDateTime(): String {
        val dateFormat = SimpleDateFormat("MMM d, yyyy | h:mm a", Locale.getDefault())
        return dateFormat.format(Date())
    }
    
       /**
     * Check if user can log another mood today (based on user setting)
     */
    private fun canLogMoodToday(): Boolean {
        val today = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        val allMoods = loadMoodsFromPrefs()
        val todayMoods = allMoods.filter { it.timestamp.startsWith(today) }
        
        // Get user's mood frequency setting
        val sharedPrefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val maxMoodsPerDay = sharedPrefs.getInt("mood_frequency", 3) // Default to 3
        
        // If unlimited (-1), always allow
        if (maxMoodsPerDay == -1) return true
        
        return todayMoods.size < maxMoodsPerDay
    }
    
    /**
     * Check if enough time has passed since last mood (2 hours minimum)
     */
    private fun enoughTimePassed(): Boolean {
        val allMoods = loadMoodsFromPrefs()
        if (allMoods.isEmpty()) return true
        
        val lastMood = allMoods.first()
        val lastMoodTime = parseDateTime(lastMood.timestamp)
        val currentTime = Date()
        
        return (currentTime.time - lastMoodTime.time) >= MIN_TIME_BETWEEN_MOODS
    }
    
    /**
     * Parse datetime string back to Date object
     */
    private fun parseDateTime(dateTimeString: String): Date {
        val dateFormat = SimpleDateFormat("MMM d, yyyy | h:mm a", Locale.getDefault())
        return dateFormat.parse(dateTimeString) ?: Date()
    }

    /**
     * Data class representing a mood entry
     * Contains emoji, label, and timestamp
     */
    data class MoodEntry(
        val emoji: String,
        val label: String,
        val timestamp: String
    )


    /**
     * Updates all mood insights with beautiful UI
     * This is called when fragment loads and after saving new mood
     */
    private fun updateMoodInsights() {
        updateStreakDisplay()
        updateWeeklySummary()
        updateMoodInsight()
    }
    
    /**
     * Updates the streak card with current streak information
     */
    private fun updateStreakDisplay() {
        val streak = calculateMoodStreak()
        
        if (streak > 0) {
            streakText.text = "$streak Day Good Mood Streak!"
            streakSubtitle.text = when {
                streak >= 7 -> "Amazing! You're on fire! 🔥"
                streak >= 5 -> "Fantastic! Keep it going! 💪"
                streak >= 3 -> "Great job! You're doing well! ✨"
                else -> "Nice start! Keep it up! 🌟"
            }
            streakEmoji.text = "😄"
        } else {
            streakText.text = "Start Your Streak!"
            streakSubtitle.text = "Log a good mood to begin! 🌱"
            streakEmoji.text = "🌱"
        }
    }

    /**
     * Updates the weekly summary with mood statistics
     */
    private fun updateWeeklySummary() {
        // Clear existing stats
        moodStatsContainer.removeAllViews()
        
        val weeklyStats = getWeeklyMoodStats()
        
        if (weeklyStats.isEmpty()) {
            val emptyText = TextView(requireContext())
            emptyText.text = "No moods logged this week yet"
            emptyText.setTextColor(resources.getColor(R.color.text_secondary, null))
            emptyText.textSize = 14f
            emptyText.setPadding(0, 8, 0, 8)
            moodStatsContainer.addView(emptyText)
            return
        }
        
        // Create stat rows for each mood
        for ((emoji, count) in weeklyStats) {
            val statRow = createStatRow(emoji, count, weeklyStats.values.sum())
            moodStatsContainer.addView(statRow)
        }
    }
    
    /**
     * Creates a beautiful stat row for mood statistics
     */
    private fun createStatRow(emoji: String, count: Int, total: Int): View {
        val context = requireContext()
        val row = LinearLayout(context)
        row.orientation = LinearLayout.HORIZONTAL
        row.setPadding(0, 8, 0, 8)
        row.gravity = android.view.Gravity.CENTER_VERTICAL
        
        // Emoji
        val emojiText = TextView(context)
        emojiText.text = emoji
        emojiText.textSize = 20f
        emojiText.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        
        // Mood label
        val labelText = TextView(context)
        labelText.text = getMoodLabelFromEmoji(emoji)
        labelText.setTextColor(resources.getColor(R.color.text_primary, null))
        labelText.textSize = 14f
        labelText.layoutParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        ).apply {
            marginStart = 16
        }
        
        // Count
        val countText = TextView(context)
        countText.text = "$count time${if (count != 1) "s" else ""}"
        countText.setTextColor(resources.getColor(R.color.text_secondary, null))
        countText.textSize = 14f
        countText.textAlignment = View.TEXT_ALIGNMENT_VIEW_END
        
        // Progress bar
        val progressBar = android.widget.ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal)
        progressBar.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            8
        ).apply {
            topMargin = 4
        }
        progressBar.max = total
        progressBar.progress = count
        progressBar.progressTintList = resources.getColorStateList(R.color.primary, null)
        
        // Container for the row
        val container = LinearLayout(context)
        container.orientation = LinearLayout.VERTICAL
        
        val textRow = LinearLayout(context)
        textRow.orientation = LinearLayout.HORIZONTAL
        textRow.addView(emojiText)
        textRow.addView(labelText)
        textRow.addView(countText)
        
        container.addView(textRow)
        container.addView(progressBar)
        
        return container
    }
    
    /**
     * Updates the insight card with personalized mood insights
     */
    private fun updateMoodInsight() {
        val insight = generateMoodInsight()
        insightText.text = insight
    }

    /**
     * Calculate current good mood streak (consecutive days with good/happy moods)
     */
    private fun calculateMoodStreak(): Int {
        val allMoods = loadMoodsFromPrefs()
        val moodsByDate = groupMoodsByDate(allMoods)
        
        var streak = 0
        val calendar = Calendar.getInstance()
        
        // Go backwards from today
        for (i in 0..6) { // Check last 7 days
            calendar.time = Date()
            calendar.add(Calendar.DAY_OF_YEAR, -i)
            val dateKey = formatDateForGrouping(calendar.time)
            
            val dayMoods = moodsByDate[dateKey] ?: emptyList()
            if (dayMoods.any { it.emoji in listOf("🙂", "😄") }) {
                streak++
            } else {
                break // Streak broken
            }
        }
        return streak
    }
    
    /**
     * Get weekly mood statistics
     */
    private fun getWeeklyMoodStats(): Map<String, Int> {
        val allMoods = loadMoodsFromPrefs()
        val calendar = Calendar.getInstance()
        val weeklyMoods = mutableListOf<MoodEntry>()
        
        // Get moods from last 7 days
        for (i in 0..6) {
            calendar.time = Date()
            calendar.add(Calendar.DAY_OF_YEAR, -i)
            val dateKey = formatDateForGrouping(calendar.time)
            
            val dayMoods = allMoods.filter { 
                formatDateForGrouping(parseDateTime(it.timestamp)) == dateKey 
            }
            weeklyMoods.addAll(dayMoods)
        }
        
        // Count each mood type
        return weeklyMoods.groupingBy { it.emoji }.eachCount()
    }
    
    /**
     * Generate personalized mood insight
     */
    private fun generateMoodInsight(): String {
        val allMoods = loadMoodsFromPrefs()
        if (allMoods.isEmpty()) {
            return "Start logging your moods to get insights! 🌟"
        }
        
        val insights = mutableListOf<String>()
        
        // Time-based insight
        val morningMoods = allMoods.filter { 
            val hour = parseDateTime(it.timestamp).hours
            hour in 6..11 
        }
        val eveningMoods = allMoods.filter { 
            val hour = parseDateTime(it.timestamp).hours
            hour in 18..23 
        }
        
        if (morningMoods.size > eveningMoods.size * 1.5) {
            insights.add("You usually log moods in the morning! 🌅")
        } else if (eveningMoods.size > morningMoods.size * 1.5) {
            insights.add("You prefer logging moods in the evening! 🌙")
        }
        
        // Mood pattern insight
        val recentMoods = allMoods.take(5)
        val goodMoods = recentMoods.count { it.emoji in listOf("🙂", "😄") }
        val badMoods = recentMoods.count { it.emoji in listOf("😢", "😟") }
        
        if (goodMoods > badMoods * 2) {
            insights.add("You've been in a great mood lately! 😊")
        } else if (badMoods > goodMoods) {
            insights.add("Remember, tough times don't last! 💪")
        }
        
        // Most common mood
        val mostCommonMood = allMoods.groupingBy { it.emoji }.eachCount().maxByOrNull { it.value }
        if (mostCommonMood != null) {
            val moodLabel = getMoodLabelFromEmoji(mostCommonMood.key)
            insights.add("Your most common mood is $moodLabel ${mostCommonMood.key}")
        }
        
        return insights.randomOrNull() ?: "Keep tracking your moods for more insights! 📊"
    }
    
    /**
     * Format date for grouping (same format as groupMoodsByDate uses)
     */
    private fun formatDateForGrouping(date: Date): String {
        val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        return dateFormat.format(date)
    }
    
    /**
     * Get mood label from emoji
     */
    private fun getMoodLabelFromEmoji(emoji: String): String {
        return when (emoji) {
            "😢" -> "Very Sad"
            "😟" -> "Worried"
            "😐" -> "Neutral"
            "🙂" -> "Good"
            "😄" -> "Happy"
            else -> "Unknown"
        }
    }



    /**
     * Displays moods grouped by day in expandable cards
     */
    private fun displayCalendarView() {
        // Clear existing views
        calendarContainer.removeAllViews()
        
        // Load all moods
        val allMoods = loadMoodsFromPrefs()
        
        if (allMoods.isEmpty()) {
            val emptyText = TextView(requireContext())
            emptyText.text = "No moods logged yet"
            emptyText.textSize = 14f
            emptyText.gravity = android.view.Gravity.CENTER
            emptyText.setPadding(16, 32, 16, 32)
            calendarContainer.addView(emptyText)
            return
        }
        
        // Group moods by date
        val moodsByDate = groupMoodsByDate(allMoods)
        
        // Create card for each date
        for ((date, moods) in moodsByDate) {
            val dayCard = createDayCard(date, moods)
            calendarContainer.addView(dayCard)
        }
    }

    /**
     * Groups moods by date (all moods from same day together)
     * Returns: Map of "Oct 5, 2025" -> List of moods
     */
    private fun groupMoodsByDate(moods: List<MoodEntry>): Map<String, List<MoodEntry>> {
        val grouped = mutableMapOf<String, MutableList<MoodEntry>>()
        
        for (mood in moods) {
            // Extract just the date part (remove time)
            val date = mood.timestamp.substringBefore(" |")
            
            // Add mood to this date's list
            if (!grouped.containsKey(date)) {
                grouped[date] = mutableListOf()
            }
            grouped[date]?.add(mood)
        }
        
        return grouped
    }

    /**
     * Creates an expandable card for one day's moods
     */
    private fun createDayCard(date: String, moods: List<MoodEntry>): View {
        val context = requireContext()
        
        // Main card view
        val cardView = com.google.android.material.card.MaterialCardView(context)
        val cardLayoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        )
        cardLayoutParams.setMargins(0, 0, 0, 16)
        cardView.layoutParams = cardLayoutParams
        cardView.radius = 12f
        cardView.cardElevation = 4f
        cardView.setContentPadding(16, 16, 16, 16)
        
        // Container layout
        val container = LinearLayout(context)
        container.orientation = LinearLayout.VERTICAL
        
        // Header (always visible)
        val header = LinearLayout(context)
        header.orientation = LinearLayout.HORIZONTAL
        header.setPadding(0, 0, 0, 8)
        
        // Date text
        val dateText = TextView(context)
        dateText.text = date
        dateText.textSize = 16f
        dateText.setTypeface(null, android.graphics.Typeface.BOLD)
        val dateLayoutParams = LinearLayout.LayoutParams(
            0,
            LinearLayout.LayoutParams.WRAP_CONTENT,
            1f
        )
        dateText.layoutParams = dateLayoutParams
        
        // Calculate dominant mood
        val dominantMood = moods.groupingBy { it.emoji }.eachCount().maxByOrNull { it.value }?.key ?: "😐"
        
        // Mood summary
        val summaryText = TextView(context)
        summaryText.text = "$dominantMood  (${moods.size} mood${if (moods.size != 1) "s" else ""})"
        summaryText.textSize = 14f
        
        header.addView(dateText)
        header.addView(summaryText)
        
        // Details container (expandable)
        val detailsContainer = LinearLayout(context)
        detailsContainer.orientation = LinearLayout.VERTICAL
        detailsContainer.visibility = View.GONE  // Hidden by default
        
        // Add each mood to details
        for (mood in moods) {
            val moodRow = LinearLayout(context)
            moodRow.orientation = LinearLayout.HORIZONTAL
            moodRow.setPadding(16, 8, 0, 8)
            
            val moodText = TextView(context)
            moodText.text = "${mood.emoji} ${mood.label}"
            moodText.textSize = 14f
            val moodLayoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
            moodText.layoutParams = moodLayoutParams
            
            val timeText = TextView(context)
            timeText.text = mood.timestamp.substringAfter("| ")  // Just time part
            timeText.textSize = 12f
            timeText.setTextColor(resources.getColor(R.color.text_secondary, null))
            
            moodRow.addView(moodText)
            moodRow.addView(timeText)
            detailsContainer.addView(moodRow)
        }
        
        // Make card clickable to expand/collapse
        var isExpanded = false
        cardView.setOnClickListener {
            isExpanded = !isExpanded
            detailsContainer.visibility = if (isExpanded) View.VISIBLE else View.GONE
            
            // Optional: Change background color when expanded
            if (isExpanded) {
                cardView.setCardBackgroundColor(resources.getColor(R.color.primary_light, null))
            } else {
                cardView.setCardBackgroundColor(resources.getColor(android.R.color.white, null))
            }
        }
        
        // Assemble card
        container.addView(header)
        container.addView(detailsContainer)
        cardView.addView(container)
        
        return cardView
    }
}
