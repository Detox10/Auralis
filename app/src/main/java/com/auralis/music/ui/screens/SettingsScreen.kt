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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.auralis.music.BuildConfig
import com.auralis.music.MainViewModel
import com.auralis.music.data.remote.LyricsTranslationClient
import com.auralis.music.data.remote.ReleaseUpdateInfo
import com.auralis.music.player.CrossfadeCalculator
import com.auralis.music.source.AudioQualitySelector
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(viewModel: MainViewModel, onNavigate: (String) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    val sleepTimerEpoch by viewModel.sleepTimerEndEpochMs.collectAsState()
    val smartPlaylistsEnabled by viewModel.smartPlaylistsEnabled.collectAsState()
    val lyricsTranslationEnabled by viewModel.lyricsTranslationEnabled.collectAsState()
    val lyricsTargetLang by viewModel.lyricsTargetLang.collectAsState()
    val lyricsTranslateEndpoint by viewModel.lyricsTranslateEndpoint.collectAsState()
    val githubUpdateRepo by viewModel.githubUpdateRepo.collectAsState()
    val smbEnabled by viewModel.smbEnabled.collectAsState()
    val smbHost by viewModel.smbHost.collectAsState()
    val smbShare by viewModel.smbShare.collectAsState()
    val smbBasePath by viewModel.smbBasePath.collectAsState()
    val smbUsername by viewModel.smbUsername.collectAsState()
    val smbGuestMode by viewModel.smbGuestMode.collectAsState()

    var qualityDialogTarget by remember { mutableStateOf<String?>(null) }
    var showCrossfadeDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showSleepTimerDialog by remember { mutableStateOf(false) }
    var showTranslationDialog by remember { mutableStateOf(false) }
    var showSmbDialog by remember { mutableStateOf(false) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var updateCheckResult by remember { mutableStateOf<Result<ReleaseUpdateInfo>?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }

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
        item { SettingsActionRow("Playback Speed", "${playbackSpeed}x >", onClick = { showSpeedDialog = true }) }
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
        item {
            SettingsActionRow(
                title = "Sleep Timer",
                actionText = if (sleepTimerEpoch > System.currentTimeMillis()) "Active >" else "Off >",
                onClick = { showSleepTimerDialog = true }
            )
        }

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
        item { SettingsActionRow("Lyrics Provider", "LRCLIB (Active)") }
        item {
            SettingsActionRow(
                title = "Lyrics Translation",
                actionText = if (lyricsTranslationEnabled) "${lyricsTargetLang.uppercase()} >" else "Off >",
                onClick = { showTranslationDialog = true }
            )
        }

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
        item {
            SettingsActionRow(
                title = "Network / SMB",
                actionText = if (smbEnabled && smbHost.isNotBlank()) "$smbHost >" else "Setup >",
                onClick = { showSmbDialog = true }
            )
        }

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

        item { SettingsSectionTitle("Library & Stats") }
        item { SettingsActionRow("Listening Statistics", ">", onClick = { onNavigate("ListeningStats") }) }
        item { SettingsActionRow("History", ">", onClick = { onNavigate("Library") }) }
        item {
            SettingsSwitchRow(
                title = "Smart Playlists",
                checked = smartPlaylistsEnabled,
                onCheckedChange = { viewModel.setSmartPlaylistsEnabled(it) }
            )
        }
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

        item { SettingsSectionTitle("Data & Privacy") }
        item { SettingsActionRow("Backup/Restore", ">", onClick = { onNavigate("BackupPrivacy") }) }
        item { SettingsActionRow("Privacy Settings", ">", onClick = { onNavigate("BackupPrivacy") }) }

        item { SettingsSectionTitle("System") }
        item { SettingsActionRow("Version", BuildConfig.VERSION_NAME) }
        item { SettingsActionRow("Check for Updates", ">", onClick = { showUpdateDialog = true }) }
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

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column {
                    speeds.forEach { sp ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                viewModel.setPlaybackSpeed(sp)
                                showSpeedDialog = false
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = playbackSpeed == sp, onClick = {
                                viewModel.setPlaybackSpeed(sp)
                                showSpeedDialog = false
                            })
                            Spacer(Modifier.width(8.dp))
                            Text("${sp}x")
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSleepTimerDialog) {
        val options = listOf(0 to "Off", 15 to "15 minutes", 30 to "30 minutes", 60 to "60 minutes")
        AlertDialog(
            onDismissRequest = { showSleepTimerDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    options.forEach { (mins, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                val epoch = if (mins == 0) 0L else System.currentTimeMillis() + mins * 60_000L
                                viewModel.setSleepTimerEndEpochMs(epoch)
                                showSleepTimerDialog = false
                            }.padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepTimerDialog = false }) { Text("Close") } }
        )
    }

    if (showTranslationDialog) {
        var enabledInput by remember(lyricsTranslationEnabled) { mutableStateOf(lyricsTranslationEnabled) }
        var langInput by remember(lyricsTargetLang) { mutableStateOf(lyricsTargetLang) }
        var endpointInput by remember(lyricsTranslateEndpoint) { mutableStateOf(lyricsTranslateEndpoint) }
        var apiKeyInput by remember { mutableStateOf(viewModel.getLyricsTranslateApiKey()) }
        AlertDialog(
            onDismissRequest = { showTranslationDialog = false },
            title = { Text("Lyrics Translation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable Translation")
                        Switch(checked = enabledInput, onCheckedChange = { enabledInput = it })
                    }
                    Text("Target Language", style = MaterialTheme.typography.labelMedium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        LyricsTranslationClient.SUPPORTED_LANGUAGES.take(4).forEach { (code, _) ->
                            FilterChip(
                                selected = langInput == code,
                                onClick = { langInput = code },
                                label = { Text(code.uppercase()) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = endpointInput,
                        onValueChange = { endpointInput = it },
                        label = { Text("LibreTranslate HTTPS URL (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = apiKeyInput,
                        onValueChange = { apiKeyInput = it },
                        label = { Text("LibreTranslate API Key (optional)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setLyricsTranslationEnabled(enabledInput)
                    viewModel.setLyricsTargetLang(langInput)
                    viewModel.setLyricsTranslateEndpoint(endpointInput)
                    viewModel.saveLyricsTranslateApiKey(apiKeyInput)
                    showTranslationDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showTranslationDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSmbDialog) {
        var enabledIn by remember(smbEnabled) { mutableStateOf(smbEnabled) }
        var hostIn by remember(smbHost) { mutableStateOf(smbHost) }
        var shareIn by remember(smbShare) { mutableStateOf(smbShare) }
        var pathIn by remember(smbBasePath) { mutableStateOf(smbBasePath) }
        var userIn by remember(smbUsername) { mutableStateOf(smbUsername) }
        var passIn by remember { mutableStateOf(viewModel.getSmbPassword()) }
        var guestIn by remember(smbGuestMode) { mutableStateOf(smbGuestMode) }
        var smbTestStatus by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showSmbDialog = false },
            title = { Text("Network / SMB2/3 Share") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable SMB Source")
                        Switch(checked = enabledIn, onCheckedChange = { enabledIn = it })
                    }
                    OutlinedTextField(value = hostIn, onValueChange = { hostIn = it }, label = { Text("Host / LAN IP") }, singleLine = true)
                    OutlinedTextField(value = shareIn, onValueChange = { shareIn = it }, label = { Text("Share Name") }, singleLine = true)
                    OutlinedTextField(value = pathIn, onValueChange = { pathIn = it }, label = { Text("Subfolder (optional)") }, singleLine = true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Guest Mode")
                        Switch(checked = guestIn, onCheckedChange = { guestIn = it })
                    }
                    if (!guestIn) {
                        OutlinedTextField(value = userIn, onValueChange = { userIn = it }, label = { Text("Username") }, singleLine = true)
                        OutlinedTextField(
                            value = passIn,
                            onValueChange = { passIn = it },
                            label = { Text("Password (Encrypted)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true
                        )
                    }
                    OutlinedButton(onClick = {
                        smbTestStatus = "Testing connection..."
                        scope.launch {
                            val res = viewModel.testSmbConnection(hostIn, shareIn, pathIn, userIn, passIn, guestIn)
                            smbTestStatus = res.fold(
                                onSuccess = { count -> "Connected! Indexed $count audio files." },
                                onFailure = { err -> "Failed: ${err.message}" }
                            )
                        }
                    }) { Text("Test Connection") }
                    if (smbTestStatus != null) {
                        Text(smbTestStatus!!, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveSmbSettings(enabledIn, hostIn, shareIn, pathIn, userIn, passIn, guestIn)
                    showSmbDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = {
                    viewModel.saveSmbSettings(false, "", "", "", "", "", true)
                    showSmbDialog = false
                }) { Text("Disconnect") }
            }
        )
    }

    if (showUpdateDialog) {
        var repoInput by remember(githubUpdateRepo) {
            mutableStateOf(githubUpdateRepo.ifBlank { BuildConfig.GITHUB_REPO })
        }
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("Check for Updates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Installed version: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = repoInput,
                        onValueChange = { repoInput = it },
                        label = { Text("GitHub Repo (owner/repo)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            viewModel.setGithubUpdateRepo(repoInput)
                            isCheckingUpdate = true
                            scope.launch {
                                updateCheckResult = viewModel.checkForUpdates(repoInput)
                                isCheckingUpdate = false
                            }
                        },
                        enabled = !isCheckingUpdate
                    ) {
                        Text(if (isCheckingUpdate) "Checking..." else "Check GitHub Releases")
                    }
                    updateCheckResult?.fold(
                        onSuccess = { info ->
                            Text(
                                text = if (info.isUpdateAvailable) {
                                    "Update available: ${info.latestVersion}"
                                } else {
                                    "Up to date (latest: ${info.latestVersion})"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(info.releaseNotes, style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(onClick = {
                                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(info.htmlUrl))
                                context.startActivity(intent)
                            }) { Text("Open Release on GitHub") }
                        },
                        onFailure = { err ->
                            Text(err.message ?: "Update check failed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showUpdateDialog = false }) { Text("Close") } }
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
