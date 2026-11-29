package com.auralis.music

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.auralis.music.player.PlaybackService
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.sin

@RunWith(AndroidJUnit4::class)
class PlaybackServiceIntegrationTest {

    private lateinit var context: Context
    private lateinit var app: AuralisApplication
    private lateinit var wavFile: File
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        app = context as AuralisApplication
        wavFile = File(context.cacheDir, "auralis_test_tone.wav")
        writeOneSecondWav(wavFile)
    }

    @After
    fun tearDown() {
        runBlocking {
            app.settingsRepository.setEqualizerEnabled(false)
            app.settingsRepository.setCrossfadeSeconds(0)
        }
        controller?.let { ctrl ->
            InstrumentationUtil.runOnMainSync {
                ctrl.stop()
                ctrl.release()
            }
        }
        controllerFuture?.let { future ->
            InstrumentationUtil.runOnMainSync {
                MediaController.releaseFuture(future)
            }
        }
        if (wavFile.exists()) wavFile.delete()
    }

    @Test
    fun playbackService_playsLocalWav_supportsPauseSeekEqAndCrossfade() {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        val mediaController = future.get(10, TimeUnit.SECONDS)
        controller = mediaController

        runBlocking {
            app.settingsRepository.setEqualizerEnabled(true)
            app.settingsRepository.setEqualizerBands("300,150,0,-150,300")
            app.settingsRepository.setCrossfadeSeconds(3)
        }

        InstrumentationUtil.runOnMainSync {
            mediaController.setMediaItem(MediaItem.fromUri(Uri.fromFile(wavFile)))
            mediaController.prepare()
            mediaController.play()
        }

        val reachedPlaying = waitUntil(timeoutMs = 10_000L) {
            var readyAndPlaying = false
            InstrumentationUtil.runOnMainSync {
                readyAndPlaying = mediaController.playbackState == Player.STATE_READY &&
                    mediaController.isPlaying
            }
            readyAndPlaying
        }
        assertTrue("Expected MediaController to reach STATE_READY and playing", reachedPlaying)

        InstrumentationUtil.runOnMainSync {
            mediaController.pause()
            mediaController.seekTo(500L)
        }

        val pausedAndSeeked = waitUntil(timeoutMs = 5_000L) {
            var ok = false
            InstrumentationUtil.runOnMainSync {
                ok = !mediaController.isPlaying &&
                    mediaController.playbackState == Player.STATE_READY &&
                    mediaController.currentPosition >= 400L
            }
            ok
        }
        assertTrue("Expected MediaController to pause and seek cleanly", pausedAndSeeked)

        InstrumentationUtil.runOnMainSync {
            assertFalse(mediaController.isPlaying)
            assertNull(mediaController.playerError)
            assertEquals(Player.STATE_READY, mediaController.playbackState)
        }
    }

    private fun waitUntil(timeoutMs: Long, condition: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (condition()) return true
            Thread.sleep(100L)
        }
        return false
    }

    private fun writeOneSecondWav(target: File) {
        val sampleRate = 44100
        val numSamples = sampleRate // 1 second mono 16-bit PCM
        val dataSize = numSamples * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1.toShort()) // PCM format
            putShort(1.toShort()) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // byte rate
            putShort(2.toShort()) // block align
            putShort(16.toShort()) // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcm = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until numSamples) {
            val sample = (sin(2.0 * PI * 440.0 * i / sampleRate) * 16000.0).toInt().toShort()
            pcm.putShort(sample)
        }

        FileOutputStream(target).use { out ->
            out.write(header)
            out.write(pcm.array())
        }
    }

    private object InstrumentationUtil {
        fun runOnMainSync(block: () -> Unit) {
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().runOnMainSync(block)
        }
    }
}
