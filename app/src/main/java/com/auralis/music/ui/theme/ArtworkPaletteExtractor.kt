package com.auralis.music.ui.theme

import android.content.Context
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ArtworkPaletteColors(
    val dominantColor: Color,
    val accentColor: Color
)

object ArtworkPaletteSelector {

    /**
     * Pure Kotlin swatch selection helper so palette prioritization can be unit-tested on JVM.
     */
    fun selectPaletteArgb(
        darkMutedArgb: Int?,
        darkVibrantArgb: Int?,
        lightMutedArgb: Int?,
        lightVibrantArgb: Int?,
        mutedArgb: Int?,
        vibrantArgb: Int?,
        dominantArgb: Int?,
        isDarkTheme: Boolean,
        fallbackDominantArgb: Int,
        fallbackAccentArgb: Int
    ): Pair<Int, Int> {
        val dominant = if (isDarkTheme) {
            darkMutedArgb ?: darkVibrantArgb ?: mutedArgb ?: dominantArgb ?: fallbackDominantArgb
        } else {
            lightMutedArgb ?: lightVibrantArgb ?: mutedArgb ?: dominantArgb ?: fallbackDominantArgb
        }
        val accent = if (isDarkTheme) {
            vibrantArgb ?: darkVibrantArgb ?: mutedArgb ?: fallbackAccentArgb
        } else {
            vibrantArgb ?: lightVibrantArgb ?: mutedArgb ?: fallbackAccentArgb
        }
        return dominant to accent
    }

    suspend fun extractColors(
        context: Context,
        artworkUrl: String?,
        isDarkTheme: Boolean,
        fallbackDominant: Color,
        fallbackAccent: Color
    ): ArtworkPaletteColors {
        if (artworkUrl.isNullOrBlank()) {
            return ArtworkPaletteColors(fallbackDominant, fallbackAccent)
        }
        return withContext(Dispatchers.IO) {
            try {
                val loader = ImageLoader(context)
                val request = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .size(128)
                    .allowHardware(false)
                    .build()
                val result = loader.execute(request)
                val bitmap = (result as? SuccessResult)?.drawable?.let { it as? BitmapDrawable }?.bitmap
                    ?: return@withContext ArtworkPaletteColors(fallbackDominant, fallbackAccent)

                val palette = Palette.from(bitmap).generate()
                val (domArgb, accArgb) = selectPaletteArgb(
                    darkMutedArgb = palette.darkMutedSwatch?.rgb,
                    darkVibrantArgb = palette.darkVibrantSwatch?.rgb,
                    lightMutedArgb = palette.lightMutedSwatch?.rgb,
                    lightVibrantArgb = palette.lightVibrantSwatch?.rgb,
                    mutedArgb = palette.mutedSwatch?.rgb,
                    vibrantArgb = palette.vibrantSwatch?.rgb,
                    dominantArgb = palette.dominantSwatch?.rgb,
                    isDarkTheme = isDarkTheme,
                    fallbackDominantArgb = fallbackDominant.toArgb(),
                    fallbackAccentArgb = fallbackAccent.toArgb()
                )
                ArtworkPaletteColors(Color(domArgb), Color(accArgb))
            } catch (_: Exception) {
                ArtworkPaletteColors(fallbackDominant, fallbackAccent)
            }
        }
    }
}

@Composable
fun rememberArtworkPalette(
    artworkUrl: String?,
    dynamicArtworkEnabled: Boolean
): ArtworkPaletteColors {
    val context = LocalContext.current
    val fallbackDominant = MaterialTheme.colorScheme.primaryContainer
    val fallbackAccent = MaterialTheme.colorScheme.primary
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f

    var targetColors by remember(fallbackDominant, fallbackAccent) {
        mutableStateOf(ArtworkPaletteColors(fallbackDominant, fallbackAccent))
    }

    LaunchedEffect(artworkUrl, dynamicArtworkEnabled, isDarkTheme) {
        targetColors = if (dynamicArtworkEnabled) {
            ArtworkPaletteSelector.extractColors(
                context = context,
                artworkUrl = artworkUrl,
                isDarkTheme = isDarkTheme,
                fallbackDominant = fallbackDominant,
                fallbackAccent = fallbackAccent
            )
        } else {
            ArtworkPaletteColors(fallbackDominant, fallbackAccent)
        }
    }

    val animatedDominant by animateColorAsState(
        targetValue = targetColors.dominantColor,
        animationSpec = tween(durationMillis = 500),
        label = "artworkDominant"
    )
    val animatedAccent by animateColorAsState(
        targetValue = targetColors.accentColor,
        animationSpec = tween(durationMillis = 500),
        label = "artworkAccent"
    )

    return ArtworkPaletteColors(animatedDominant, animatedAccent)
}
