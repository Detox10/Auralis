package com.auralis.music.data.repository

import com.auralis.music.ui.screens.LicenseRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupAndLicensesTest {

    @Test
    fun `validateBackupHeader accepts current schema version and rejects invalid versions`() {
        assertTrue(BackupRestoreManager.validateBackupHeader(1))
        assertFalse(BackupRestoreManager.validateBackupHeader(0))
        assertFalse(BackupRestoreManager.validateBackupHeader(-1))
        assertFalse(BackupRestoreManager.validateBackupHeader(99))
    }

    @Test
    fun `license registry includes NewPipeExtractor GPLv3, Media3, AppAuth, and SMBJ`() {
        val deps = LicenseRegistry.dependencies
        assertEquals(10, deps.size)
        val newPipe = deps.firstOrNull { it.name.contains("NewPipeExtractor") }
        assertTrue(newPipe != null && newPipe.license.contains("GPLv3"))

        val media3 = deps.firstOrNull { it.name.contains("Media3") }
        assertTrue(media3 != null && media3.license.contains("Apache"))

        val appAuth = deps.firstOrNull { it.name.contains("AppAuth") }
        assertTrue(appAuth != null && appAuth.license.contains("Apache"))

        val smbj = deps.firstOrNull { it.name.contains("SMBJ") }
        assertTrue(smbj != null && smbj.license.contains("Apache"))
    }
}
