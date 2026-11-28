package com.auralis.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import com.auralis.music.MainViewModel
import com.auralis.music.player.EqualizerUtil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val isEnabled by viewModel.equalizerEnabled.collectAsState()
    val bandsString by viewModel.equalizerBands.collectAsState()
    
    val eqInfo = remember { EqualizerUtil.getEqualizerInfo() }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Equalizer") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (!eqInfo.isAvailable) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Equalizer is not supported on this device.")
            }
            return@Scaffold
        }

        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (eqInfo.isSoftwareFallback) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "Software DSP Mode (Hardware Equalizer unavailable)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Enable Equalizer", style = MaterialTheme.typography.titleMedium)
                Switch(checked = isEnabled, onCheckedChange = { viewModel.setEqualizerEnabled(it) })
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Parse existing bands or initialize to 0
            val bandLevels = remember(bandsString, eqInfo) {
                val levels = mutableListOf<Short>()
                val saved = if (bandsString.isNotEmpty()) bandsString.split(",").mapNotNull { it.toShortOrNull() } else emptyList()
                for (i in 0 until eqInfo.numBands) {
                    if (i < saved.size) {
                        levels.add(saved[i])
                    } else {
                        levels.add(0)
                    }
                }
                levels
            }
            
            Row(modifier = Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                for (i in 0 until eqInfo.numBands) {
                    val freq = eqInfo.bandFrequencies.getOrNull(i) ?: 0
                    val freqLabel = if (freq >= 1000000) "${freq / 1000000}kHz" else "${freq / 1000}Hz"
                    
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Text("${bandLevels[i] / 100} dB", style = MaterialTheme.typography.bodySmall)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .padding(vertical = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Slider(
                                value = bandLevels[i].toFloat(),
                                onValueChange = { newValue ->
                                    val newLevels = bandLevels.toMutableList()
                                    newLevels[i] = newValue.toInt().toShort()
                                    viewModel.setEqualizerBands(newLevels.joinToString(","))
                                },
                                valueRange = eqInfo.minLevel.toFloat()..eqInfo.maxLevel.toFloat(),
                                modifier = Modifier
                                    .fillMaxHeight(0.8f) // use a percentage of height to constrain width after rotation
                                    .rotate(-90f),
                                enabled = isEnabled
                            )
                        }
                        Text(freqLabel, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Button(
                onClick = {
                    val reset = List(eqInfo.numBands.toInt()) { 0.toShort() }
                    viewModel.setEqualizerBands(reset.joinToString(","))
                },
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enabled = isEnabled
            ) {
                Text("Reset")
            }
        }
    }
}
