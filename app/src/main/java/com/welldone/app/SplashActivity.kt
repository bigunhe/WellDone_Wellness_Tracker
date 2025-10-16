package com.welldone.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity

/**
 * Splash screen displayed when app launches
 * Shows for 2 seconds then navigates to main app
 * 
 * This provides a professional first impression and allows
 * the app to initialize properly before showing the main UI
 */
class SplashActivity : AppCompatActivity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)
        
        // Wait 2 seconds then go to MainActivity
        // Using Handler to delay navigation without blocking UI thread
        Handler(Looper.getMainLooper()).postDelayed({
            // Start main activity
            val intent = Intent(this, MainActivity::class.java)
            startActivity(intent)
            
            // Close splash so user can't go back to it
            // This prevents users from accidentally returning to splash
            finish()
        }, 2000) // 2000 milliseconds = 2 seconds
    }
}
