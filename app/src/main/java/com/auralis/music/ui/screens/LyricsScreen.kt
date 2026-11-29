package com.auralis.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.auralis.music.MainViewModel
import com.auralis.music.ui.components.AuralisEmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsScreen(
    viewModel: MainViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lyrics by viewModel.lyrics.collectAsState()
    val isLoading by viewModel.lyricsLoading.collectAsState()
    val currentPosition by viewModel.currentPosition.collectAsState()
    val translationEnabled by viewModel.lyricsTranslationEnabled.collectAsState()
    val translatedLines by viewModel.translatedLyrics.collectAsState()
    val isTranslating by viewModel.lyricsTranslating.collectAsState()
    val translationError by viewModel.lyricsTranslationError.collectAsState()
    var showBilingual by remember(translationEnabled) { mutableStateOf(translationEnabled) }

    LaunchedEffect(showBilingual, lyrics) {
        if (showBilingual && lyrics != null && translatedLines == null && !isTranslating) {
            viewModel.translateCurrentLyrics()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lyrics") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (lyrics != null && lyrics!!.lines.isNotEmpty()) {
                        IconButton(onClick = {
                            showBilingual = !showBilingual
                            if (showBilingual && translatedLines == null) {
                                viewModel.translateCurrentLyrics()
                            }
                        }) {
                            Icon(
                                Icons.Default.Translate,
                                contentDescription = "Toggle Bilingual Translation",
                                tint = if (showBilingual) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (lyrics == null) {
                AuralisEmptyState(
                    message = "No lyrics found for this song.",
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                val lines = lyrics!!.lines
                if (lyrics!!.isSynced && lines.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentPadding = PaddingValues(vertical = 32.dp)
                    ) {
                        itemsIndexed(lines) { index, line ->
                            val nextLineTime = if (index < lines.lastIndex) lines[index + 1].timeMs else Long.MAX_VALUE
                            val isActive = currentPosition in line.timeMs until nextLineTime
                            
                            val style = if (isActive) MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold) 
                                        else MaterialTheme.typography.headlineSmall
                            val color = if (isActive) MaterialTheme.colorScheme.primary 
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

                            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                Text(
                                    text = line.text,
                                    style = style,
                                    color = color
                                )
                                if (showBilingual) {
                                    val trText = translatedLines?.getOrNull(index)?.text
                                    if (!trText.isNullOrBlank() && trText != line.text) {
                                        Text(
                                            text = trText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isActive) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (isTranslating) {
                            item {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                            }
                        } else if (showBilingual && translationError != null) {
                            item {
                                Text(
                                    text = "Translation fallback: $translationError",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.padding(top = 8.dp)
                                )
                            }
                        }
                    }
                } else {
                    // Plain text fallback
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    ) {
                        item {
                            Text(
                                text = lyrics!!.rawText ?: "No lyrics available.",
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            }
        }
    }
}
