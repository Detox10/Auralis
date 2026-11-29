package com.auralis.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class OpenSourceDependency(
    val name: String,
    val version: String,
    val license: String,
    val upstream: String,
    val purpose: String
)

object LicenseRegistry {
    val dependencies = listOf(
        OpenSourceDependency(
            name = "AndroidX Media3 (ExoPlayer & MediaSession)",
            version = "1.4.1",
            license = "Apache License 2.0",
            upstream = "Google / AndroidX",
            purpose = "Core audio playback engine, MediaSessionService, and bounded stream caching"
        ),
        OpenSourceDependency(
            name = "NewPipeExtractor",
            version = "v0.26.5",
            license = "GNU GPLv3",
            upstream = "https://github.com/TeamNewPipe/NewPipeExtractor",
            purpose = "Pluggable remote YouTube stream metadata extraction"
        ),
        OpenSourceDependency(
            name = "LRCLIB",
            version = "REST API",
            license = "MIT / Open Data",
            upstream = "https://lrclib.net",
            purpose = "Synchronized LRC lyrics provider"
        ),
        OpenSourceDependency(
            name = "AndroidX Room",
            version = "2.6.1",
            license = "Apache License 2.0",
            upstream = "Google / AndroidX",
            purpose = "Structured SQLite persistence for playlists, favorites, history, and queue"
        ),
        OpenSourceDependency(
            name = "AndroidX DataStore",
            version = "1.2.1",
            license = "Apache License 2.0",
            upstream = "Google / AndroidX",
            purpose = "User preferences persistence"
        ),
        OpenSourceDependency(
            name = "Coil",
            version = "2.6.0",
            license = "Apache License 2.0",
            upstream = "https://coil-kt.github.io/coil/",
            purpose = "Asynchronous album artwork loading"
        ),
        OpenSourceDependency(
            name = "Jetpack Compose & Material 3",
            version = "BOM 2024.06.00",
            license = "Apache License 2.0",
            upstream = "Google / AndroidX",
            purpose = "Declarative UI toolkit and adaptive layouts"
        ),
        OpenSourceDependency(
            name = "AndroidX Palette",
            version = "1.0.0",
            license = "Apache License 2.0",
            upstream = "Google / AndroidX",
            purpose = "Dynamic artwork color extraction"
        ),
        OpenSourceDependency(
            name = "AppAuth for Android",
            version = "0.11.1",
            license = "Apache License 2.0",
            upstream = "https://github.com/openid/AppAuth-Android",
            purpose = "OAuth 2.0 PKCE authentication for Google / YouTube account sync"
        ),
        OpenSourceDependency(
            name = "SMBJ",
            version = "0.13.0",
            license = "Apache License 2.0",
            upstream = "https://github.com/hierynomus/smbj",
            purpose = "Read-only SMB2/3 LAN network music source"
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About & Open Source Licenses") },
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Auralis Music Player", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Version 1.0.0 (Alpha) • Native Kotlin + Jetpack Compose + Media3",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "GPLv3 Notice: Auralis incorporates NewPipeExtractor under GNU GPLv3. Remote stream extraction is an optional pluggable source subject to upstream availability.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            items(LicenseRegistry.dependencies) { dep ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = dep.name,
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = dep.version,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "License: ${dep.license}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = dep.purpose,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = dep.upstream,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
