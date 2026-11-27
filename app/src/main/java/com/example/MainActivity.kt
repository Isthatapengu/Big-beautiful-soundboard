package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.SoundboardScreen
import com.example.ui.SoundboardViewModel
import com.example.ui.theme.BWordSoundboardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BWordSoundboardTheme {
                val viewModel: SoundboardViewModel = viewModel()
                SoundboardScreen(viewModel = viewModel)
            }
        }
    }
}
