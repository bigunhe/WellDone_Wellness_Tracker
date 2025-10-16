package com.welldone.app.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.welldone.app.R

/**
 * AlarmReceiver handles the alarm broadcasts for hydration reminders
 * When an alarm triggers, it shows a notification to remind the user to drink water
 */
class AlarmReceiver : BroadcastReceiver() {

    /**
     * Called when the alarm triggers
     * Shows a notification reminding the user to drink water
     */
    override fun onReceive(context: Context, intent: Intent) {
        // Show the hydration reminder notification
        NotificationHelper.showHydrationNotification(context)
    }
}

/**
 * NotificationHelper handles all notification creation and display
 * Creates notification channels and shows hydration reminder notifications
 */
object NotificationHelper {
    
    // Notification channel ID for hydration reminders
    private const val CHANNEL_ID = "hydration_reminders"
    private const val NOTIFICATION_ID = 1001

    /**
     * Creates the notification channel for hydration reminders
     * This is required for Android 8.0 (API level 26) and above
     * @param context The application context
     */
    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notification_channel_description)
            }
            
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    /**
     * Shows a hydration reminder notification
     * Displays a notification with water emoji and reminder message
     * @param context The application context
     */
    fun showHydrationNotification(context: Context) {
        // Create notification channel if it doesn't exist
        createNotificationChannel(context)
        
        // Create intent to open the app when notification is clicked
        val intent = Intent(context, com.welldone.app.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        // Build the notification
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification) // We'll create this icon
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(context.getString(R.string.notification_message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()
        
        // Show the notification
        with(NotificationManagerCompat.from(context)) {
            // Check if we have permission to show notifications
            val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else {
                true // Permission not required on older Android versions
            }
            
            if (hasPermission) {
                notify(NOTIFICATION_ID, notification)
                android.util.Log.d("NotificationHelper", "Notification sent successfully!")
            } else {
                android.util.Log.e("NotificationHelper", "No notification permission!")
            }
        }
    }
}
