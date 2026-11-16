package com.auralis.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.auralis.music.ui.AuralisApp
import com.auralis.music.ui.theme.AuralisTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AuralisTheme {
                AuralisApp(viewModel = viewModel)
            }
        }
    }
}

