package com.auralis.music.data.repository

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsRepositoryTest {

    private lateinit var testDir: File
    private lateinit var testScope: TestScope
    private lateinit var settingsRepo: SettingsRepository

    @Before
    fun setup() {
        testDir = File(System.getProperty("java.io.tmpdir"), "ds_test_${UUID.randomUUID()}")
        testDir.mkdirs()
        val tempFile = File(testDir, "test_settings.preferences_pb")
        val testDispatcher = UnconfinedTestDispatcher()
        testScope = TestScope(testDispatcher)

        val dataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { tempFile }
        )
        settingsRepo = SettingsRepository(dataStore)
    }

    @After
    fun tearDown() {
        testScope.cancel()
        testDir.deleteRecursively()
    }

    @Test
    fun testDefaultPreferences() = runTest {
        assertEquals("system", settingsRepo.themeFlow.first())
        assertEquals(1.0f, settingsRepo.playbackSpeedFlow.first(), 0.001f)
        assertFalse(settingsRepo.skipSilenceFlow.first())
        assertEquals(0, settingsRepo.crossfadeSecondsFlow.first())
        assertFalse(settingsRepo.automixEnabledFlow.first())
        assertFalse(settingsRepo.shuffleModeFlow.first())
        assertEquals(0, settingsRepo.repeatModeFlow.first())
        assertEquals(0L, settingsRepo.sleepTimerEndEpochMsFlow.first())
        assertEquals("Highest", settingsRepo.wifiCeilingFlow.first())
        assertEquals("High", settingsRepo.mobileCeilingFlow.first())
        assertTrue(settingsRepo.dynamicArtworkFlow.first())
        assertTrue(settingsRepo.youtubeEnabledFlow.first())
        assertTrue(settingsRepo.localEnabledFlow.first())
        assertFalse(settingsRepo.offlineModeFlow.first())
    }

    @Test
    fun testThemePersistence() = runTest {
        settingsRepo.setTheme("dark")
        assertEquals("dark", settingsRepo.themeFlow.first())
    }

    @Test
    fun testPlaybackSpeedPersistence() = runTest {
        settingsRepo.setPlaybackSpeed(1.5f)
        assertEquals(1.5f, settingsRepo.playbackSpeedFlow.first(), 0.001f)
    }

    @Test
    fun testSkipSilencePersistence() = runTest {
        settingsRepo.setSkipSilence(true)
        assertTrue(settingsRepo.skipSilenceFlow.first())
    }

    @Test
    fun testShufflePersistence() = runTest {
        settingsRepo.setShuffleMode(true)
        assertTrue(settingsRepo.shuffleModeFlow.first())
    }

    @Test
    fun testRepeatPersistence() = runTest {
        settingsRepo.setRepeatMode(2) // Repeat All
        assertEquals(2, settingsRepo.repeatModeFlow.first())
    }

    @Test
    fun testCrossfadeSecondsPersistence() = runTest {
        settingsRepo.setCrossfadeSeconds(8)
        assertEquals(8, settingsRepo.crossfadeSecondsFlow.first())
    }

    @Test
    fun testSleepTimerPersistence() = runTest {
        val targetEpochMs = System.currentTimeMillis() + 1800000L
        settingsRepo.setSleepTimerEndEpochMs(targetEpochMs)
        assertEquals(targetEpochMs, settingsRepo.sleepTimerEndEpochMsFlow.first())
    }

    @Test
    fun testQueueActiveIndexPersistence() = runTest {
        settingsRepo.setQueueActiveIndex(4)
        assertEquals(4, settingsRepo.queueActiveIndexFlow.first())
    }

    @Test
    fun testQueueActivePositionPersistence() = runTest {
        settingsRepo.setQueueActivePosition(125000L)
        assertEquals(125000L, settingsRepo.queueActivePositionFlow.first())
    }

    @Test
    fun testOfflineModePersistence() = runTest {
        settingsRepo.setOfflineMode(true)
        assertTrue(settingsRepo.offlineModeFlow.first())
    }

    @Test
    fun testWifiQualityCeilingPersistence() = runTest {
        settingsRepo.setWifiCeiling("Medium")
        assertEquals("Medium", settingsRepo.wifiCeilingFlow.first())
    }

    @Test
    fun testMobileQualityCeilingPersistence() = runTest {
        settingsRepo.setMobileCeiling("Low")
        assertEquals("Low", settingsRepo.mobileCeilingFlow.first())
    }
}
