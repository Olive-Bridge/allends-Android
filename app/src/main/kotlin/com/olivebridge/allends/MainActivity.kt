package com.olivebridge.allends

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.olivebridge.allends.core.designsystem.AllEndsTheme
import com.olivebridge.allends.navigation.AllEndsRoot

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val container = (application as AllEndsApplication).container
        setContent {
            AllEndsTheme {
                AllEndsRoot(container)
            }
        }
    }
}
