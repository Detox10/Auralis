package com.auralis.music.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.auralis.music.MainViewModel
import com.auralis.music.player.CrossfadeCalculator
import com.auralis.music.source.AudioQualitySelector
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: MainViewModel, onNavigate: (String) -> Unit, modifier: Modifier = Modifier) {
    val theme by viewModel.theme.collectAsState()
    val dynamicArtwork by viewModel.dynamicArtwork.collectAsState()
    val skipSilence by viewModel.skipSilence.collectAsState()
    val youtubeEnabled by viewModel.youtubeEnabled.collectAsState()
    val localEnabled by viewModel.localEnabled.collectAsState()
    val playbackSpeed by viewModel.playbackSpeed.collectAsState()
    val crossfadeSeconds by viewModel.crossfadeSeconds.collectAsState()
    val automixEnabled by viewModel.automixEnabled.collectAsState()
    val isOffline by viewModel.isOfflineMode.collectAsState()
    val wifiCeiling by viewModel.wifiCeiling.collectAsState()
    val mobileCeiling by viewModel.mobileCeiling.collectAsState()
    val googleStatus by viewModel.googleAccountStatus.collectAsState()

    var qualityDialogTarget by remember { mutableStateOf<String?>(null) }
    var showCrossfadeDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 32.dp, bottom = 96.dp)
    ) {
        item {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)
            )
        }

        item { SettingsSectionTitle("Playback") }
        item { SettingsActionRow("Equalizer", ">", onClick = { onNavigate("Equalizer") }) }
        item { SettingsActionRow("Playback Speed", "${playbackSpeed}x >") }
        item { 
            SettingsSwitchRow(
                title = "Skip Silence", 
                checked = skipSilence, 
                onCheckedChange = { viewModel.setSkipSilence(it) }
            ) 
        }
        item {
            SettingsActionRow(
                title = "Crossfade",
                actionText = if (crossfadeSeconds == 0) "Off >" else "${crossfadeSeconds}s >",
                onClick = { showCrossfadeDialog = true }
            )
        }
        item { SettingsSwitchRow("Sleep Timer", false, enabled = false, subtitle = "NOT_IMPLEMENTED") }

        item { SettingsSectionTitle("Audio Quality") }
        item {
            SettingsActionRow(
                title = "Wi-Fi Quality",
                actionText = "$wifiCeiling >",
                onClick = { qualityDialogTarget = "wifi" }
            )
        }
        item {
            SettingsActionRow(
                title = "Mobile Data Quality",
                actionText = "$mobileCeiling >",
                onClick = { qualityDialogTarget = "mobile" }
            )
        }

        item { SettingsSectionTitle("Lyrics") }
        item { SettingsSwitchRow("Lyrics Provider", false, enabled = false, subtitle = "CONFIGURATION_REQUIRED") }
        item { SettingsSwitchRow("Lyrics Translation", false, enabled = false, subtitle = "CONFIGURATION_REQUIRED") }

        item { SettingsSectionTitle("Sources") }
        item { 
            SettingsSwitchRow(
                title = "Enable YouTube Streaming", 
                checked = youtubeEnabled, 
                onCheckedChange = { viewModel.setYoutubeEnabled(it) }
            ) 
        }
        item { 
            SettingsSwitchRow(
                title = "Enable Local Music", 
                checked = localEnabled, 
                onCheckedChange = { viewModel.setLocalEnabled(it) }
            ) 
        }
        item { SettingsSwitchRow("JioSaavn", false, enabled = false, subtitle = "CONFIGURATION_REQUIRED") }
        item { SettingsSwitchRow("Network/SMB", false, enabled = false, subtitle = "CONFIGURATION_REQUIRED") }
        item { SettingsSwitchRow("Module/Addon Sources", false, enabled = false, subtitle = "NOT_IMPLEMENTED") }

        item { SettingsSectionTitle("Downloads & Offline") }
        item { SettingsActionRow("Downloads", ">", onClick = { onNavigate("Downloads") }) }
        item { SettingsSwitchRow("Offline Mode", checked = isOffline, onCheckedChange = { viewModel.setOfflineMode(it) }) }
        item { SettingsActionRow("Manage Storage", ">", onClick = { onNavigate("Storage") }) }

        item { SettingsSectionTitle("Appearance") }
        item {
            SettingsActionRow(
                title = "Theme",
                actionText = "${theme.replaceFirstChar { it.uppercase() }} >",
                onClick = { showThemeDialog = true }
            )
        }
        item { 
            SettingsSwitchRow(
                title = "Dynamic Colors", 
                checked = dynamicArtwork, 
                onCheckedChange = { viewModel.setDynamicArtwork(it) }
            ) 
        }
        item { SettingsSwitchRow("Canvas / Animated Artwork", false, enabled = false, subtitle = "NOT_IMPLEMENTED") }

        item { SettingsSectionTitle("Library & Stats") }
        item { SettingsActionRow("Listening Statistics", "NOT_IMPLEMENTED", onClick = null) }
        item { SettingsActionRow("History", "NOT_IMPLEMENTED", onClick = null) }
        item { SettingsActionRow("Smart Playlists", "NOT_IMPLEMENTED", onClick = null) }
        item {
            SettingsSwitchRow(
                title = "Automix",
                checked = automixEnabled,
                onCheckedChange = { viewModel.setAutomixEnabled(it) },
                subtitle = "Smart outro cue detection & beat-matched transitions"
            )
        }
        
        item { SettingsSectionTitle("Integrations") }
        item { SettingsActionRow("Last.fm Scrobbling", ">", onClick = { onNavigate("Integrations") }) }
        item { SettingsActionRow("ListenBrainz Scrobbling", ">", onClick = { onNavigate("Integrations") }) }
        item { SettingsActionRow("Discord Rich Presence", ">", onClick = { onNavigate("Integrations") }) }
        item {
            SettingsActionRow(
                title = "Google / YouTube Account",
                actionText = if (googleStatus.isConnected) "Connected >" else "Setup >",
                onClick = { onNavigate("Integrations") }
            )
        }
        item { SettingsSwitchRow("Listen Together", false, enabled = false, subtitle = "CONFIGURATION_REQUIRED") }

        item { SettingsSectionTitle("Data & Privacy") }
        item { SettingsActionRow("Backup/Restore", ">", onClick = { onNavigate("BackupPrivacy") }) }
        item { SettingsActionRow("Privacy Settings", ">", onClick = { onNavigate("BackupPrivacy") }) }

        item { SettingsSectionTitle("System") }
        item { SettingsActionRow("Version", "1.0.0 (Alpha)") }
        item { SettingsActionRow("Check for Updates", ">", onClick = {}) }
        item { SettingsActionRow("Diagnostics (Dev)", ">", onClick = { onNavigate("Diagnostics") }) }
        item { SettingsActionRow("About & Open Source", ">", onClick = { onNavigate("Licenses") }) }
    }

    if (qualityDialogTarget != null) {
        val isWifi = qualityDialogTarget == "wifi"
        val currentSelection = if (isWifi) wifiCeiling else mobileCeiling
        AlertDialog(
            onDismissRequest = { qualityDialogTarget = null },
            title = { Text(if (isWifi) "Wi-Fi Audio Quality" else "Mobile Data Audio Quality") },
            text = {
                Column {
                    AudioQualitySelector.QUALITY_OPTIONS.forEach { option ->
                        val subtitle = when (option) {
                            "Low" -> "Up to 64 kbps (Data Saver)"
                            "Medium" -> "Up to 128 kbps (Balanced)"
                            "High" -> "Up to 192 kbps (High)"
                            else -> "Best available stream"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isWifi) viewModel.setWifiCeiling(option) else viewModel.setMobileCeiling(option)
                                    qualityDialogTarget = null
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = currentSelection.equals(option, ignoreCase = true),
                                onClick = {
                                    if (isWifi) viewModel.setWifiCeiling(option) else viewModel.setMobileCeiling(option)
                                    qualityDialogTarget = null
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(text = option, style = MaterialTheme.typography.bodyLarge)
                                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { qualityDialogTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCrossfadeDialog) {
        var sliderSeconds by remember(crossfadeSeconds) { mutableIntStateOf(crossfadeSeconds) }
        AlertDialog(
            onDismissRequest = { showCrossfadeDialog = false },
            title = { Text("Crossfade Duration") },
            text = {
                Column {
                    Text(
                        text = if (sliderSeconds == 0) "Off (Gapless)" else "$sliderSeconds seconds",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Slider(
                        value = sliderSeconds.toFloat(),
                        onValueChange = { sliderSeconds = it.roundToInt() },
                        valueRange = CrossfadeCalculator.MIN_CROSSFADE_SECONDS.toFloat()..CrossfadeCalculator.MAX_CROSSFADE_SECONDS.toFloat(),
                        steps = CrossfadeCalculator.MAX_CROSSFADE_SECONDS - 1
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Off", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("12s", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setCrossfadeSeconds(sliderSeconds)
                    showCrossfadeDialog = false
                }) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCrossfadeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showThemeDialog) {
        val themeOptions = listOf("system" to "System Default", "dark" to "Dark (Obsidian)", "light" to "Light (Warm Cream)")
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("App Theme") },
            text = {
                Column {
                    themeOptions.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setTheme(key)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = theme.equals(key, ignoreCase = true),
                                onClick = {
                                    viewModel.setTheme(key)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun SettingsSectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

@Composable
fun SettingsSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)? = null,
    enabled: Boolean = true,
    subtitle: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) {}
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
            if (subtitle != null) {
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.primary,
                checkedTrackColor = MaterialTheme.colorScheme.primaryContainer,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledCheckedThumbColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                disabledCheckedTrackColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                disabledUncheckedThumbColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                disabledUncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            )
        )
    }
}

@Composable
fun SettingsActionRow(title: String, actionText: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick?.invoke() }
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onBackground)
        Text(text = actionText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
