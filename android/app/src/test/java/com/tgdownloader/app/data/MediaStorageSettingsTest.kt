package com.tgdownloader.app.data

import org.junit.Assert.*
import org.junit.Test

class MediaStorageSettingsTest {
    @Test fun `names strip traversal controls and separators`() {
        val value = safeExportFileName("../../secret\\name:\u0000.mp4", "media")
        assertFalse(value.contains('/'))
        assertFalse(value.contains('\\'))
        assertFalse(value.contains(':'))
        assertFalse(value.contains('\u0000'))
        assertTrue(value.endsWith(".mp4"))
    }
    @Test fun `long CJK and emoji names stay within UTF8 limit without splitting codepoints`() {
        val value = safeExportFileName("中文😀".repeat(100) + ".mp4", "media")
        assertTrue(value.toByteArray(Charsets.UTF_8).size <= 220)
        assertTrue(value.endsWith(".mp4"))
        assertEquals(value, String(value.toByteArray(Charsets.UTF_8), Charsets.UTF_8))
    }
    @Test fun `empty or dot names get safe fallback`() {
        assertEquals("media", safeExportFileName("...", "..."))
        assertEquals("video.mp4", safeExportFileName("", "video.mp4"))
    }
    @Test fun `ordinary name stays untouched`() {
        assertEquals("旅行记录 01.mp4", safeExportFileName("旅行记录 01.mp4", "media"))
    }
}
