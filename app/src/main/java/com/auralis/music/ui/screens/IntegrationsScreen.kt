package com.auralis.music.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.auralis.music.MainViewModel
import com.auralis.music.data.local.SecureCredentialStore
import com.auralis.music.data.remote.ScrobblerManager
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntegrationsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val store = viewModel.scrobblerManager.credentialStore
    val googleStatus by viewModel.googleAccountStatus.collectAsState()
    val isSyncingYouTube by viewModel.isSyncingYouTube.collectAsState()
    val syncMessage by viewModel.youTubeSyncMessage.collectAsState()

    var customClientId by remember(googleStatus.customClientId) { mutableStateOf(googleStatus.customClientId) }
    var googleError by remember { mutableStateOf<String?>(null) }

    val googleAuthLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.handleGoogleAuthResult(result.data)
    }

    var lbEnabled by remember { mutableStateOf(store.isEnabled(ScrobblerManager.TOGGLE_LISTENBRAINZ)) }
    var lbToken by remember { mutableStateOf(store.getSecret(SecureCredentialStore.KEY_LISTENBRAINZ_TOKEN)) }

    var lastFmEnabled by remember { mutableStateOf(store.isEnabled(ScrobblerManager.TOGGLE_LASTFM)) }
    var lastFmKey by remember { mutableStateOf(store.getSecret(SecureCredentialStore.KEY_LASTFM_API_KEY)) }
    var lastFmSecret by remember { mutableStateOf(store.getSecret(SecureCredentialStore.KEY_LASTFM_API_SECRET)) }
    var lastFmSession by remember { mutableStateOf(store.getSecret(SecureCredentialStore.KEY_LASTFM_SESSION_KEY)) }

    var discordEnabled by remember { mutableStateOf(store.isEnabled(ScrobblerManager.TOGGLE_DISCORD)) }
    var discordWebhook by remember { mutableStateOf(store.getSecret(SecureCredentialStore.KEY_DISCORD_WEBHOOK_URL)) }

    var savedBanner by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("External Integrations") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (savedBanner != null || googleError != null || syncMessage != null) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = if (googleError != null) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = googleError ?: syncMessage ?: savedBanner!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (googleError != null) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Google / YouTube Account", style = MaterialTheme.typography.titleMedium)
                        val statusText = if (googleStatus.isConnected) {
                            val identity = googleStatus.email.ifBlank { googleStatus.displayName.ifBlank { "Connected Account" } }
                            val syncInfo = if (googleStatus.lastSyncMs > 0L) {
                                " • Last synced: ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(googleStatus.lastSyncMs))}"
                            } else ""
                            "Connected as $identity$syncInfo"
                        } else {
                            "Disconnected — connect to sync YouTube Likes & Playlists"
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (googleStatus.isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        OutlinedTextField(
                            value = customClientId,
                            onValueChange = { customClientId = it },
                            label = { Text("Android OAuth Client ID (see docs/GOOGLE_OAUTH_SETUP.md)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.saveGoogleClientId(customClientId)
                                    googleError = null
                                    savedBanner = "Google OAuth Client ID saved."
                                }
                            ) {
                                Text("Save Client ID")
                            }
                            if (!googleStatus.isConnected) {
                                Button(
                                    onClick = {
                                        viewModel.saveGoogleClientId(customClientId)
                                        googleError = null
                                        val intentRes = viewModel.buildGoogleAuthIntent()
                                        intentRes.fold(
                                            onSuccess = { googleAuthLauncher.launch(it) },
                                            onFailure = { err -> googleError = err.message }
                                        )
                                    },
                                    enabled = !isSyncingYouTube
                                ) {
                                    Text("Connect Google Account")
                                }
                            } else {
                                Button(
                                    onClick = {
                                        googleError = null
                                        viewModel.syncYouTubeAccount()
                                    },
                                    enabled = !isSyncingYouTube
                                ) {
                                    Text(if (isSyncingYouTube) "Syncing..." else "Sync Now")
                                }
                            }
                        }

                        if (googleStatus.isConnected) {
                            TextButton(
                                onClick = {
                                    googleError = null
                                    viewModel.disconnectGoogleAccount(clearSyncedCache = true)
                                }
                            ) {
                                Text("Disconnect & Revoke", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ListenBrainz Scrobbling", style = MaterialTheme.typography.titleMedium)
                            Switch(checked = lbEnabled, onCheckedChange = {
                                lbEnabled = it
                                store.setEnabled(ScrobblerManager.TOGGLE_LISTENBRAINZ, it)
                            })
                        }
                        OutlinedTextField(
                            value = lbToken,
                            onValueChange = { lbToken = it },
                            label = { Text("User Token (Encrypted at rest)") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Last.fm Scrobbling", style = MaterialTheme.typography.titleMedium)
                            Switch(checked = lastFmEnabled, onCheckedChange = {
                                lastFmEnabled = it
                                store.setEnabled(ScrobblerManager.TOGGLE_LASTFM, it)
                            })
                        }
                        OutlinedTextField(
                            value = lastFmKey,
                            onValueChange = { lastFmKey = it },
                            label = { Text("API Key") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = lastFmSecret,
                            onValueChange = { lastFmSecret = it },
                            label = { Text("API Secret") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = lastFmSession,
                            onValueChange = { lastFmSession = it },
                            label = { Text("Session Key") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Discord Rich Presence (HTTPS Bridge)", style = MaterialTheme.typography.titleMedium)
                            Switch(checked = discordEnabled, onCheckedChange = {
                                discordEnabled = it
                                store.setEnabled(ScrobblerManager.TOGGLE_DISCORD, it)
                            })
                        }
                        OutlinedTextField(
                            value = discordWebhook,
                            onValueChange = { discordWebhook = it },
                            label = { Text("HTTPS Webhook URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        store.putSecret(SecureCredentialStore.KEY_LISTENBRAINZ_TOKEN, lbToken.trim())
                        store.putSecret(SecureCredentialStore.KEY_LASTFM_API_KEY, lastFmKey.trim())
                        store.putSecret(SecureCredentialStore.KEY_LASTFM_API_SECRET, lastFmSecret.trim())
                        store.putSecret(SecureCredentialStore.KEY_LASTFM_SESSION_KEY, lastFmSession.trim())
                        store.putSecret(SecureCredentialStore.KEY_DISCORD_WEBHOOK_URL, discordWebhook.trim())
                        savedBanner = "Credentials encrypted with Android Keystore and saved."
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save Encrypted Credentials")
                }
            }
        }
    }
}
