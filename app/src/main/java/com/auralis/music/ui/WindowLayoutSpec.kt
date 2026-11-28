package com.auralis.music.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

enum class AuralisWidthClass {
    COMPACT,
    MEDIUM,
    EXPANDED
}

enum class NowPlayingLayoutMode {
    PORTRAIT_COMPACT,
    LANDSCAPE_PHONE_TWO_PANE,
    TABLET_THREE_PANE
}

data class AuralisWindowSpec(
    val widthDp: Int,
    val heightDp: Int,
    val widthClass: AuralisWidthClass,
    val isLandscape: Boolean,
    val nowPlayingLayoutMode: NowPlayingLayoutMode,
    val useNavigationRail: Boolean
)

object WindowLayoutClassifier {

    const val MEDIUM_MIN_DP = 600
    const val EXPANDED_MIN_DP = 840

    fun classifyWidth(widthDp: Int): AuralisWidthClass {
        return when {
            widthDp >= EXPANDED_MIN_DP -> AuralisWidthClass.EXPANDED
            widthDp >= MEDIUM_MIN_DP -> AuralisWidthClass.MEDIUM
            else -> AuralisWidthClass.COMPACT
        }
    }

    fun resolveNowPlayingLayout(widthDp: Int, heightDp: Int): NowPlayingLayoutMode {
        val widthClass = classifyWidth(widthDp)
        return when {
            widthClass == AuralisWidthClass.EXPANDED -> NowPlayingLayoutMode.TABLET_THREE_PANE
            widthDp > heightDp -> NowPlayingLayoutMode.LANDSCAPE_PHONE_TWO_PANE
            else -> NowPlayingLayoutMode.PORTRAIT_COMPACT
        }
    }

    fun shouldUseNavigationRail(widthClass: AuralisWidthClass): Boolean {
        return widthClass != AuralisWidthClass.COMPACT
    }

    fun buildSpec(widthDp: Int, heightDp: Int): AuralisWindowSpec {
        val widthClass = classifyWidth(widthDp)
        return AuralisWindowSpec(
            widthDp = widthDp,
            heightDp = heightDp,
            widthClass = widthClass,
            isLandscape = widthDp > heightDp,
            nowPlayingLayoutMode = resolveNowPlayingLayout(widthDp, heightDp),
            useNavigationRail = shouldUseNavigationRail(widthClass)
        )
    }
}

@Composable
fun rememberAuralisWindowSpec(): AuralisWindowSpec {
    val config = LocalConfiguration.current
    return WindowLayoutClassifier.buildSpec(
        widthDp = config.screenWidthDp,
        heightDp = config.screenHeightDp
    )
}
