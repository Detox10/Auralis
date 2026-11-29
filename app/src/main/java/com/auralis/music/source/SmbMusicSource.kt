package com.auralis.music.source

import android.content.Context
import android.util.Log
import com.auralis.music.data.local.SecureCredentialStore
import com.auralis.music.data.repository.SettingsRepository
import com.auralis.music.domain.Song
import com.auralis.music.domain.StreamResult
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.net.URLEncoder
import java.util.EnumSet
import java.util.concurrent.TimeUnit

data class SmbConnectionConfig(
    val enabled: Boolean,
    val host: String,
    val shareName: String,
    val basePath: String,
    val username: String,
    val guestMode: Boolean,
    val password: String
)

/**
 * Read-only SMB2/3 LAN music source backed by SMBJ.
 * Strictly isolated: unreachable LAN shares return empty results without affecting Local or YouTube sources.
 */
class SmbMusicSource(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val credentialStore: SecureCredentialStore = SecureCredentialStore(context)
) : MusicSource {

    override val id = "smb"
    override val displayName = "Network / SMB"

    override val canSearch = true
    override val canStream = true
    override val canDownload = false
    override val hasMetadata = false
    override val hasLyrics = false
    override val supportsQualitySelection = false
    override val requiresAuthentication = false

    @Volatile
    private var indexedTracks: List<Song> = emptyList()

    companion object {
        val SUPPORTED_EXTENSIONS = setOf("mp3", "flac", "m4a", "ogg", "opus", "wav")
        private const val MAX_INDEXED_FILES = 500
        private const val MAX_DEPTH = 4
        private const val TIMEOUT_MS = 5000L

        fun isSupportedAudioFile(fileName: String): Boolean {
            val ext = fileName.substringAfterLast('.', "").lowercase()
            return ext in SUPPORTED_EXTENSIONS
        }

        fun buildSmbLogicalUri(smbPath: String): String {
            return "auralis://smb/?path=${URLEncoder.encode(smbPath, "UTF-8")}"
        }

        fun createClient(): SMBClient {
            val config = SmbConfig.builder()
                .withTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .withSoTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .build()
            return SMBClient(config)
        }
    }

    suspend fun loadConfig(): SmbConnectionConfig {
        return SmbConnectionConfig(
            enabled = settingsRepository.smbEnabledFlow.first(),
            host = settingsRepository.smbHostFlow.first(),
            shareName = settingsRepository.smbShareFlow.first(),
            basePath = settingsRepository.smbBasePathFlow.first(),
            username = settingsRepository.smbUsernameFlow.first(),
            guestMode = settingsRepository.smbGuestModeFlow.first(),
            password = credentialStore.getSecret(SecureCredentialStore.KEY_SMB_PASSWORD)
        )
    }

    fun buildAuthContext(config: SmbConnectionConfig): AuthenticationContext {
        return if (config.guestMode || config.username.isBlank()) {
            AuthenticationContext.guest()
        } else {
            AuthenticationContext(config.username, config.password.toCharArray(), null)
        }
    }

    suspend fun testConnection(overrideConfig: SmbConnectionConfig? = null): Result<Int> =
        withContext(Dispatchers.IO) {
            val config = overrideConfig ?: loadConfig()
            if (config.host.isBlank() || config.shareName.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Host and Share Name are required."))
            }
            val client = createClient()
            try {
                client.connect(config.host).use { connection ->
                    val session = connection.authenticate(buildAuthContext(config))
                    session.connectShare(config.shareName).use { share ->
                        val diskShare = share as? DiskShare
                            ?: return@withContext Result.failure(IllegalStateException("Share is not a DiskShare."))
                        val tracks = mutableListOf<Song>()
                        scanDirectory(diskShare, config.basePath, 0, tracks)
                        indexedTracks = tracks
                        Result.success(tracks.size)
                    }
                }
            } catch (e: Exception) {
                Log.w("AURALIS_SMB", "SMB connection check failed: ${e.javaClass.simpleName}")
                Result.failure(e)
            } finally {
                try { client.close() } catch (_: Exception) { }
            }
        }

    private fun scanDirectory(
        share: DiskShare,
        dirPath: String,
        depth: Int,
        out: MutableList<Song>
    ) {
        if (depth > MAX_DEPTH || out.size >= MAX_INDEXED_FILES) return
        val entries = try {
            share.list(dirPath)
        } catch (_: Exception) {
            return
        }
        for (info in entries) {
            if (out.size >= MAX_INDEXED_FILES) break
            val name = info.fileName ?: continue
            if (name == "." || name == "..") continue
            val childPath = if (dirPath.isBlank()) name else "$dirPath/$name"
            val isDir = (info.fileAttributes and 0x10L) != 0L
            if (isDir) {
                scanDirectory(share, childPath, depth + 1, out)
            } else if (isSupportedAudioFile(name)) {
                val title = name.substringBeforeLast('.')
                val folderArtist = dirPath.substringAfterLast('/', "").ifBlank { "LAN Share" }
                out.add(
                    Song(
                        id = "smb:$childPath",
                        title = title,
                        artist = folderArtist,
                        album = dirPath.ifBlank { "SMB" },
                        durationMs = 0L,
                        source = id,
                        sourceId = childPath
                    )
                )
            }
        }
    }

    override suspend fun search(query: String): List<Song> = withContext(Dispatchers.IO) {
        val config = loadConfig()
        if (!config.enabled || config.host.isBlank() || config.shareName.isBlank()) {
            return@withContext emptyList()
        }
        if (indexedTracks.isEmpty()) {
            testConnection(config)
        }
        val q = query.trim().lowercase()
        if (q.isBlank()) return@withContext indexedTracks
        indexedTracks.filter {
            it.title.lowercase().contains(q) ||
                it.artist.lowercase().contains(q) ||
                it.sourceId.lowercase().contains(q)
        }
    }

    override suspend fun getStream(song: Song): StreamResult? {
        return StreamResult(
            mediaUri = buildSmbLogicalUri(song.sourceId),
            title = song.title,
            durationMs = song.durationMs,
            source = id
        )
    }

    override fun isAvailable(): Boolean = true

    override suspend fun healthCheck(): Boolean {
        val config = loadConfig()
        if (!config.enabled || config.host.isBlank() || config.shareName.isBlank()) return false
        return testConnection(config).isSuccess
    }
}
