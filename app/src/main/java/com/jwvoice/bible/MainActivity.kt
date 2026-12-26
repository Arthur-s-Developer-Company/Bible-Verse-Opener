package com.jwvoice.bible

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.jwvoice.bible.ui.VoiceBibleApp
import com.jwvoice.bible.ui.theme.JWVoiceBibleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JWVoiceBibleTheme {
                VoiceBibleApp()
            }
        }
    }
}
