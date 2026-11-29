package com.auralis.music

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.auralis.music.ui.screens.LibraryScreen
import com.auralis.music.ui.screens.ListeningStatsScreen
import com.auralis.music.ui.screens.SearchScreen
import com.auralis.music.ui.screens.SettingsScreen
import com.auralis.music.ui.theme.AuralisTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AuralisUiSmokeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        val app = ApplicationProvider.getApplicationContext<AuralisApplication>()
        viewModel = MainViewModel(app)
    }

    @Test
    fun libraryScreen_rendersCompactModeWithoutMasterPane() {
        composeTestRule.setContent {
            AuralisTheme {
                Box(modifier = Modifier.width(390.dp).height(800.dp)) {
                    LibraryScreen(viewModel = viewModel)
                }
            }
        }

        composeTestRule.onNodeWithText("Your Library").assertIsDisplayed()
        composeTestRule.onNodeWithTag("library_master_pane").assertDoesNotExist()
        composeTestRule.onNodeWithTag("library_tab_Songs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("library_tab_Playlists").assertIsDisplayed()
    }

    @Test
    fun libraryScreen_rendersExpandedTwoPaneAndSwitchesCategories() {
        composeTestRule.setContent {
            AuralisTheme {
                Box(modifier = Modifier.requiredWidth(900.dp).height(800.dp)) {
                    LibraryScreen(viewModel = viewModel)
                }
            }
        }

        composeTestRule.onNodeWithTag("library_master_pane").assertExists()
        composeTestRule.onNodeWithTag("library_detail_pane").assertExists()
        composeTestRule.onNodeWithTag("library_detail_title").assertTextEquals("Songs")

        composeTestRule.onNodeWithTag("library_category_Playlists").performClick()
        composeTestRule.onNodeWithTag("library_detail_title").assertTextEquals("Playlists")

        composeTestRule.onNodeWithTag("library_category_Favorites").performClick()
        composeTestRule.onNodeWithTag("library_detail_title").assertTextEquals("Favorites")
    }

    @Test
    fun settingsScreen_rendersActiveSectionsAndZeroDeadStubs() {
        composeTestRule.setContent {
            AuralisTheme {
                SettingsScreen(
                    viewModel = viewModel,
                    onNavigate = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Playback").assertIsDisplayed()
        assertEquals(0, composeTestRule.onAllNodesWithText("JioSaavn", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("Listen Together", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("NOT_IMPLEMENTED", substring = true).fetchSemanticsNodes().size)
        assertEquals(0, composeTestRule.onAllNodesWithText("CONFIGURATION_REQUIRED", substring = true).fetchSemanticsNodes().size)
    }

    @Test
    fun listeningStatsScreen_rendersCleanly() {
        composeTestRule.setContent {
            AuralisTheme {
                ListeningStatsScreen(
                    viewModel = viewModel,
                    onBack = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Listening Statistics").assertIsDisplayed()
        composeTestRule.onNodeWithText("7 Days").assertIsDisplayed()
    }

    @Test
    fun searchScreen_rendersCleanly() {
        composeTestRule.setContent {
            AuralisTheme {
                SearchScreen(viewModel = viewModel)
            }
        }
        org.junit.Assert.assertTrue(
            composeTestRule.onAllNodesWithText("Search", substring = true).fetchSemanticsNodes().isNotEmpty()
        )
    }
}
