package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.firebase.configureAppCheck
import com.example.ui.NyayaApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Initialize Firebase App Check synchronously before any Firebase AI / Firestore calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            NyayaApp()
        }
    }
}
