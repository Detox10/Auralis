package com.auralis.music.player

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import com.auralis.music.source.SmbMusicSource
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2ShareAccess
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.connection.Connection
import com.hierynomus.smbj.session.Session
import com.hierynomus.smbj.share.DiskShare
import com.hierynomus.smbj.share.File
import kotlinx.coroutines.runBlocking
import java.io.IOException
import java.util.EnumSet

/**
 * Media3 read-only DataSource for `auralis://smb/?path=...` streams via SMBJ.
 */
@OptIn(UnstableApi::class)
class SmbDataSource(
    private val smbMusicSource: SmbMusicSource
) : BaseDataSource(/* isNetwork = */ true) {

    private var uri: Uri? = null
    private var client: SMBClient? = null
    private var connection: Connection? = null
    private var session: Session? = null
    private var share: DiskShare? = null
    private var smbFile: File? = null
    private var fileOffset: Long = 0L
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var opened: Boolean = false

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        val smbPath = dataSpec.uri.getQueryParameter("path")
            ?: throw IOException("Missing SMB path query parameter")

        val config = runBlocking { smbMusicSource.loadConfig() }
        if (!config.enabled || config.host.isBlank() || config.shareName.isBlank()) {
            throw IOException("SMB source is not configured or disabled")
        }

        try {
            transferInitializing(dataSpec)
            val c = SmbMusicSource.createClient()
            client = c
            val conn = c.connect(config.host)
            connection = conn
            val sess = conn.authenticate(smbMusicSource.buildAuthContext(config))
            session = sess
            val sh = sess.connectShare(config.shareName) as? DiskShare
                ?: throw IOException("SMB share is not a DiskShare")
            share = sh
            val f = sh.openFile(
                smbPath,
                EnumSet.of(AccessMask.GENERIC_READ),
                null,
                SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_OPEN,
                null
            )
            smbFile = f
            val fileLength = f.fileInformation.standardInformation.endOfFile
            fileOffset = dataSpec.position
            if (fileOffset > fileLength) {
                throw IOException("Seek position beyond EOF")
            }
            bytesRemaining = if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                dataSpec.length
            } else {
                fileLength - fileOffset
            }
            opened = true
            transferStarted(dataSpec)
            return bytesRemaining
        } catch (e: Exception) {
            close()
            throw if (e is IOException) e else IOException("Failed to open SMB stream: ${e.message}", e)
        }
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val file = smbFile ?: return C.RESULT_END_OF_INPUT

        val toRead = if (bytesRemaining == C.LENGTH_UNSET.toLong()) {
            length
        } else {
            minOf(length.toLong(), bytesRemaining).toInt()
        }
        val bytesRead = file.read(buffer, fileOffset, offset, toRead)
        if (bytesRead <= 0) {
            return C.RESULT_END_OF_INPUT
        }
        fileOffset += bytesRead
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= bytesRead
        }
        bytesTransferred(bytesRead)
        return bytesRead
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        uri = null
        try { smbFile?.close() } catch (_: Exception) { }
        try { share?.close() } catch (_: Exception) { }
        try { session?.close() } catch (_: Exception) { }
        try { connection?.close() } catch (_: Exception) { }
        try { client?.close() } catch (_: Exception) { }
        smbFile = null
        share = null
        session = null
        connection = null
        client = null
        if (opened) {
            opened = false
            transferEnded()
        }
    }
}

/**
 * Routes `auralis://smb/` URIs to SmbDataSource while keeping all other URIs
 * (including `auralis://youtube/` and local files) on the existing ResolvingDataSource path.
 */
@OptIn(UnstableApi::class)
class SmbRoutingDataSource(
    private val smbDataSource: SmbDataSource,
    private val fallbackDataSource: DataSource
) : DataSource {

    private var activeDelegate: DataSource = fallbackDataSource

    override fun addTransferListener(transferListener: TransferListener) {
        smbDataSource.addTransferListener(transferListener)
        fallbackDataSource.addTransferListener(transferListener)
    }

    override fun open(dataSpec: DataSpec): Long {
        activeDelegate = if (dataSpec.uri.scheme == "auralis" && dataSpec.uri.host == "smb") {
            smbDataSource
        } else {
            fallbackDataSource
        }
        return activeDelegate.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        activeDelegate.read(buffer, offset, length)

    override fun getUri(): Uri? = activeDelegate.uri

    override fun close() {
        activeDelegate.close()
    }
}
