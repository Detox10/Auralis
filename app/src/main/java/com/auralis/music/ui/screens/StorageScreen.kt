package com.auralis.music.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var cacheSize by remember { mutableStateOf("Calculating...") }

    fun calculateCacheSize() {
        coroutineScope.launch {
            val size = withContext(Dispatchers.IO) {
                var totalSize = 0L
                val cacheDir = context.cacheDir
                if (cacheDir != null && cacheDir.exists()) {
                    totalSize += cacheDir.walkTopDown().filter { it.isFile }.map { it.length() }.sum()
                }
                totalSize += com.auralis.music.data.local.DownloadCacheManager.getCacheSize(context)
                totalSize
            }
            cacheSize = if (size > 1024 * 1024) {
                "${size / (1024 * 1024)} MB"
            } else {
                "${size / 1024} KB"
            }
        }
    }

    LaunchedEffect(Unit) {
        calculateCacheSize()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Storage") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                Text(
                    "Cache",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Temporary Cache", style = MaterialTheme.typography.bodyLarge)
                        Text(cacheSize, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(
                        onClick = {
                            coroutineScope.launch {
                                withContext(Dispatchers.IO) {
                                    context.cacheDir?.deleteRecursively()
                                    com.auralis.music.data.local.DownloadCacheManager.clearCache(context)
                                }
                                calculateCacheSize()
                            }
                        }
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear Cache", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            
            item {
                Divider(modifier = Modifier.padding(vertical = 16.dp))
            }
            
            item {
                Text(
                    "Downloads",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            
            item {
                Text(
                    "Offline downloads will appear here once implemented.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
