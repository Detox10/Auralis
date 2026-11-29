package com.auralis.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.auralis.music.MainViewModel
import com.auralis.music.data.repository.ListeningStatsCalculator
import com.auralis.music.data.repository.StatsTimeframe
import com.auralis.music.ui.components.AuralisEmptyState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListeningStatsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit
) {
    val history by viewModel.history.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val playlists by viewModel.playlists.collectAsState()
    var timeframe by remember { mutableStateOf(StatsTimeframe.ALL_TIME) }

    val stats = remember(history, favorites.size, playlists.size, timeframe) {
        ListeningStatsCalculator.compute(
            history = history,
            favoritesCount = favorites.size,
            playlistsCount = playlists.size,
            timeframe = timeframe
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Listening Statistics") },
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
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatsTimeframe.entries.forEach { tf ->
                        FilterChip(
                            selected = timeframe == tf,
                            onClick = { timeframe = tf },
                            label = { Text(tf.label) }
                        )
                    }
                }
            }

            if (stats.totalPlays == 0) {
                item {
                    AuralisEmptyState(
                        message = "No listening activity recorded for ${timeframe.label.lowercase()} yet.",
                        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp)
                    )
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard("Total Plays", stats.totalPlays.toString(), Modifier.weight(1f))
                        StatMetricCard("Unique Tracks", stats.uniqueTracks.toString(), Modifier.weight(1f))
                    }
                }
                item {
                    val mins = stats.estimatedDurationMs / 60_000L
                    val hoursText = if (mins >= 60) "${mins / 60}h ${mins % 60}m" else "${mins}m"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatMetricCard("Est. Listening", hoursText, Modifier.weight(1f))
                        StatMetricCard("Favorites / Lists", "${stats.favoritesCount} / ${stats.playlistsCount}", Modifier.weight(1f))
                    }
                }

                if (stats.topArtists.isNotEmpty()) {
                    item {
                        Text("Top Artists", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(stats.topArtists) { artist ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(artist.artist, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                Text("${artist.playCount} plays", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                if (stats.topTracks.isNotEmpty()) {
                    item {
                        Text("Top Tracks", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(stats.topTracks) { track ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.bodyLarge)
                                    Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text("${track.playCount} plays", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                if (stats.dailyActivity.isNotEmpty()) {
                    item {
                        Text("Recent Daily Activity", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(stats.dailyActivity) { day ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(day.dayLabel, style = MaterialTheme.typography.bodyMedium)
                            Text("${day.plays} plays", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
