package com.auralis.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.auralis.music.ui.AuralisApp
import com.auralis.music.ui.theme.AuralisTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val themeMode by viewModel.theme.collectAsState()
            AuralisTheme(themeMode = themeMode) {
                AuralisApp(viewModel = viewModel)
            }
        }
    }
}

