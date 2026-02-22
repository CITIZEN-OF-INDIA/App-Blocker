package com.example.services

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Open accessibility settings
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

        // Close app UI – service works without this
        finish()
    }
}