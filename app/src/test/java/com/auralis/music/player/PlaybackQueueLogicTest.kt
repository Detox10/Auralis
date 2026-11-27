package com.auralis.music.player

import com.auralis.music.domain.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit test for deterministic playback queue management,
 * indexing mathematics, repeat/shuffle transitions, and restoration logic.
 */
class PlaybackQueueLogicTest {

    companion object {
        const val REPEAT_MODE_OFF = 0
        const val REPEAT_MODE_ONE = 1
        const val REPEAT_MODE_ALL = 2
        const val SEEK_TO_PREVIOUS_THRESHOLD_MS = 3000L
    }

    private fun createSong(id: String): Song {
        return Song(
            id = id,
            title = "Track $id",
            artist = "Artist",
            album = "Album",
            artworkUrl = null,
            durationMs = 200000L,
            source = "local",
            sourceId = "src_$id"
        )
    }

    // Pure queue logic engine modeling PlayerManager queue operations
    private class QueueEngine(
        val items: MutableList<Song> = mutableListOf(),
        var currentIndex: Int = -1,
        var currentPositionMs: Long = 0L,
        var repeatMode: Int = REPEAT_MODE_OFF,
        var shuffleEnabled: Boolean = false
    ) {
        fun setQueue(songs: List<Song>, startIndex: Int = 0) {
            items.clear()
            items.addAll(songs)
            currentIndex = if (items.isNotEmpty() && startIndex in items.indices) startIndex else if (items.isNotEmpty()) 0 else -1
            currentPositionMs = 0L
        }

        fun enqueue(song: Song) {
            items.add(song)
            if (currentIndex == -1) {
                currentIndex = 0
            }
        }

        fun playNext(song: Song) {
            val insertIndex = if (currentIndex >= 0 && currentIndex < items.size) currentIndex + 1 else items.size
            items.add(insertIndex, song)
        }

        fun dequeue(index: Int) {
            if (index !in items.indices) return
            items.removeAt(index)
            when {
                items.isEmpty() -> {
                    currentIndex = -1
                    currentPositionMs = 0L
                }
                currentIndex >= items.size -> {
                    currentIndex = items.size - 1
                }
                index < currentIndex -> {
                    currentIndex--
                }
            }
        }

        fun reorder(fromIndex: Int, toIndex: Int) {
            if (fromIndex !in items.indices || toIndex !in items.indices) return
            val item = items.removeAt(fromIndex)
            items.add(toIndex, item)
            // Adjust current index if moved
            if (currentIndex == fromIndex) {
                currentIndex = toIndex
            } else if (fromIndex < currentIndex && toIndex >= currentIndex) {
                currentIndex--
            } else if (fromIndex > currentIndex && toIndex <= currentIndex) {
                currentIndex++
            }
        }

        fun clearPlayedItems() {
            if (currentIndex > 0 && items.isNotEmpty()) {
                // Removes all items before current index
                val subList = items.subList(0, currentIndex)
                subList.clear()
                currentIndex = 0
            }
        }

        fun computeNextIndex(): Int? {
            if (items.isEmpty() || currentIndex == -1) return null
            return when (repeatMode) {
                REPEAT_MODE_ONE -> currentIndex
                REPEAT_MODE_ALL -> (currentIndex + 1) % items.size
                REPEAT_MODE_OFF -> if (currentIndex < items.size - 1) currentIndex + 1 else null
                else -> null
            }
        }

        fun computePreviousIndex(): Int? {
            if (items.isEmpty() || currentIndex == -1) return null
            // If playing beyond threshold, previous restarts current track
            if (currentPositionMs > SEEK_TO_PREVIOUS_THRESHOLD_MS) {
                return currentIndex
            }
            return when (repeatMode) {
                REPEAT_MODE_ONE -> currentIndex
                REPEAT_MODE_ALL -> if (currentIndex > 0) currentIndex - 1 else items.size - 1
                REPEAT_MODE_OFF -> if (currentIndex > 0) currentIndex - 1 else 0
                else -> null
            }
        }

        fun restoreQueue(savedItems: List<Song>, savedIndex: Int, savedPosition: Long) {
            items.clear()
            items.addAll(savedItems)
            if (items.isEmpty()) {
                currentIndex = -1
                currentPositionMs = 0L
            } else {
                currentIndex = if (savedIndex in items.indices) savedIndex else 0
                val trackDuration = items[currentIndex].durationMs
                currentPositionMs = if (savedPosition in 0L..trackDuration) savedPosition else 0L
            }
        }
    }

    @Test
    fun enqueue_addsItemToEndOfQueue() {
        val engine = QueueEngine()
        val song1 = createSong("1")
        val song2 = createSong("2")
        val song3 = createSong("3")

        engine.enqueue(song1)
        assertEquals(1, engine.items.size)
        assertEquals(0, engine.currentIndex)

        engine.enqueue(song2)
        engine.enqueue(song3)
        assertEquals(3, engine.items.size)
        assertEquals("3", engine.items.last().id)
        assertEquals(0, engine.currentIndex)
    }

    @Test
    fun playNext_insertsImmediatelyAfterCurrentTrack() {
        val engine = QueueEngine()
        val song1 = createSong("1")
        val song2 = createSong("2")
        val song3 = createSong("3")
        engine.setQueue(listOf(song1, song2, song3), startIndex = 0)

        val nextUp = createSong("next_up")
        engine.playNext(nextUp)

        assertEquals(4, engine.items.size)
        assertEquals("next_up", engine.items[1].id)
        assertEquals("2", engine.items[2].id)
        assertEquals("3", engine.items[3].id)
    }

    @Test
    fun dequeue_adjustsCurrentIndexCorrectly() {
        val engine = QueueEngine()
        val s1 = createSong("1")
        val s2 = createSong("2")
        val s3 = createSong("3")
        val s4 = createSong("4")
        engine.setQueue(listOf(s1, s2, s3, s4), startIndex = 2) // current is s3 at index 2

        // Dequeue item before current index (index 0)
        engine.dequeue(0)
        assertEquals(3, engine.items.size)
        assertEquals(1, engine.currentIndex) // shifted down to 1
        assertEquals("3", engine.items[engine.currentIndex].id)

        // Dequeue item after current index (index 2)
        engine.dequeue(2)
        assertEquals(2, engine.items.size)
        assertEquals(1, engine.currentIndex) // stays at 1

        // Dequeue current index (index 1, which is last item)
        engine.dequeue(1)
        assertEquals(1, engine.items.size)
        assertEquals(0, engine.currentIndex) // clamps to last available
    }

    @Test
    fun reorder_movesTrackAndUpdatesCurrentIndex() {
        val engine = QueueEngine()
        val s1 = createSong("1")
        val s2 = createSong("2")
        val s3 = createSong("3")
        engine.setQueue(listOf(s1, s2, s3), startIndex = 0)

        // Move currently playing track (0 -> 2)
        engine.reorder(fromIndex = 0, toIndex = 2)
        assertEquals(listOf("2", "3", "1"), engine.items.map { it.id })
        assertEquals(2, engine.currentIndex)
        assertEquals("1", engine.items[engine.currentIndex].id)

        // Move non-playing track (0 -> 1)
        engine.reorder(fromIndex = 0, toIndex = 1)
        assertEquals(listOf("3", "2", "1"), engine.items.map { it.id })
        assertEquals(2, engine.currentIndex)
    }

    @Test
    fun clearPlayedItems_removesPriorHistoryAndResetsIndexToZero() {
        val engine = QueueEngine()
        val songs = (1..5).map { createSong("$it") }
        engine.setQueue(songs, startIndex = 3) // Playing song 4 at index 3

        engine.clearPlayedItems()

        assertEquals(2, engine.items.size)
        assertEquals(0, engine.currentIndex)
        assertEquals("4", engine.items[0].id)
        assertEquals("5", engine.items[1].id)
    }

    @Test
    fun clearPlayedItems_noopWhenAtHeadOfQueue() {
        val engine = QueueEngine()
        val songs = (1..3).map { createSong("$it") }
        engine.setQueue(songs, startIndex = 0)

        engine.clearPlayedItems()

        assertEquals(3, engine.items.size)
        assertEquals(0, engine.currentIndex)
    }

    @Test
    fun nextTrack_repeatModeOff() {
        val engine = QueueEngine()
        val songs = listOf(createSong("1"), createSong("2"), createSong("3"))
        engine.setQueue(songs, startIndex = 0)
        engine.repeatMode = REPEAT_MODE_OFF

        assertEquals(1, engine.computeNextIndex())

        engine.currentIndex = 1
        assertEquals(2, engine.computeNextIndex())

        engine.currentIndex = 2
        assertNull("At end of queue with repeat off, next is null", engine.computeNextIndex())
    }

    @Test
    fun nextTrack_repeatModeAll_wrapsToBeginning() {
        val engine = QueueEngine()
        val songs = listOf(createSong("1"), createSong("2"), createSong("3"))
        engine.setQueue(songs, startIndex = 2)
        engine.repeatMode = REPEAT_MODE_ALL

        assertEquals(0, engine.computeNextIndex())
    }

    @Test
    fun nextTrack_repeatModeOne_staysOnCurrentTrack() {
        val engine = QueueEngine()
        val songs = listOf(createSong("1"), createSong("2"))
        engine.setQueue(songs, startIndex = 1)
        engine.repeatMode = REPEAT_MODE_ONE

        assertEquals(1, engine.computeNextIndex())
    }

    @Test
    fun previousTrack_positionBeyondThreshold_restartsCurrentTrack() {
        val engine = QueueEngine()
        val songs = listOf(createSong("1"), createSong("2"))
        engine.setQueue(songs, startIndex = 1)
        engine.currentPositionMs = 5000L // > 3000ms threshold

        assertEquals(1, engine.computePreviousIndex())
    }

    @Test
    fun previousTrack_repeatModeOff_atHead_clampsToZero() {
        val engine = QueueEngine()
        val songs = listOf(createSong("1"), createSong("2"))
        engine.setQueue(songs, startIndex = 0)
        engine.currentPositionMs = 1000L // <= 3000ms threshold
        engine.repeatMode = REPEAT_MODE_OFF

        assertEquals(0, engine.computePreviousIndex())
    }

    @Test
    fun previousTrack_repeatModeAll_atHead_wrapsToEnd() {
        val engine = QueueEngine()
        val songs = listOf(createSong("1"), createSong("2"), createSong("3"))
        engine.setQueue(songs, startIndex = 0)
        engine.currentPositionMs = 1000L
        engine.repeatMode = REPEAT_MODE_ALL

        assertEquals(2, engine.computePreviousIndex())
    }

    @Test
    fun restoration_validBounds_restoresExactSlotAndPosition() {
        val engine = QueueEngine()
        val songs = (1..5).map { createSong("$it") }

        engine.restoreQueue(songs, savedIndex = 3, savedPosition = 45000L)

        assertEquals(5, engine.items.size)
        assertEquals(3, engine.currentIndex)
        assertEquals("4", engine.items[engine.currentIndex].id)
        assertEquals(45000L, engine.currentPositionMs)
    }

    @Test
    fun restoration_outOfBoundsIndex_clampsToHead() {
        val engine = QueueEngine()
        val songs = listOf(createSong("1"), createSong("2"))

        // Index 10 is out of bounds
        engine.restoreQueue(songs, savedIndex = 10, savedPosition = 5000L)

        assertEquals(2, engine.items.size)
        assertEquals(0, engine.currentIndex)
        assertEquals("1", engine.items[engine.currentIndex].id)
    }

    @Test
    fun restoration_emptyQueue_resetsState() {
        val engine = QueueEngine()
        engine.restoreQueue(emptyList(), savedIndex = 2, savedPosition = 10000L)

        assertTrue(engine.items.isEmpty())
        assertEquals(-1, engine.currentIndex)
        assertEquals(0L, engine.currentPositionMs)
    }
}
