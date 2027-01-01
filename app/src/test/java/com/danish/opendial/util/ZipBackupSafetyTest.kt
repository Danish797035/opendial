package com.danish.opendial.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipBackupSafetyTest {

    @Test
    fun allowsOnlyExpectedFlatPaths() {
        assertTrue(ZipBackupSafety.isSafeEntryName("backup.json"))
        assertTrue(ZipBackupSafety.isSafeEntryName("call_logs.json"))
        assertTrue(ZipBackupSafety.isSafeEntryName("media/bg_123.jpg"))
    }

    @Test
    fun rejectsTraversalAbsoluteAndUnexpectedEntries() {
        assertFalse(ZipBackupSafety.isSafeEntryName("../evil.json"))
        assertFalse(ZipBackupSafety.isSafeEntryName("media/../../evil.sh"))
        assertFalse(ZipBackupSafety.isSafeEntryName("/etc/passwd"))
        assertFalse(ZipBackupSafety.isSafeEntryName("media\\evil.jpg"))
        assertFalse(ZipBackupSafety.isSafeEntryName("media/sub/nested.jpg"))
        assertFalse(ZipBackupSafety.isSafeEntryName("random.txt"))
        assertFalse(ZipBackupSafety.isSafeEntryName(""))
    }

    @Test
    fun safeMediaBasenameSanitizesInput() {
        assertEquals("my_photo.jpg", ZipBackupSafety.safeMediaBasename("/data/user/0/x/my photo.jpg"))
        assertEquals("asset.bin", ZipBackupSafety.safeMediaBasename("..."))
    }

    @Test
    fun rootMediaAllowlistBlocksUnexpectedFiles() {
        assertTrue(ZipBackupSafety.isAllowedRootMediaName("call_background"))
        assertTrue(ZipBackupSafety.isAllowedRootMediaName("contact_bg_12345.bin"))
        assertTrue(ZipBackupSafety.isAllowedRootMediaName("group_bg_ab12cd34.bin"))
        assertTrue(ZipBackupSafety.isAllowedRootMediaName("profile_ringtone_99.bin"))
        assertFalse(ZipBackupSafety.isAllowedRootMediaName("contact_123.bin"))
        assertFalse(ZipBackupSafety.isAllowedRootMediaName("profileInstalled"))
        assertFalse(ZipBackupSafety.isAllowedRootMediaName("../call_background"))
        assertFalse(ZipBackupSafety.isAllowedRootMediaName("shared_prefs.xml"))
    }
}
