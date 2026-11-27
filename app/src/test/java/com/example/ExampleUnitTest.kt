package com.example

import com.example.util.PasswordHasher
import com.example.util.PdfFileManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun passwordHasher_verifiesCorrectAndRejectsWrongPasswords() {
        val salt1 = PasswordHasher.generateSalt()
        val salt2 = PasswordHasher.generateSalt()
        assertNotEquals(salt1, salt2)

        val hash = PasswordHasher.hashPassword("BookoraSecure2026!", salt1)
        assertTrue(PasswordHasher.verifyPassword("BookoraSecure2026!", salt1, hash))
        assertFalse(PasswordHasher.verifyPassword("WrongPassword", salt1, hash))
    }

    @Test
    fun formatFileSize_formatsKilobytesAndMegabytes() {
        assertEquals("0 KB", PdfFileManager.formatFileSize(0L))
        assertEquals("512 KB", PdfFileManager.formatFileSize(512 * 1024L))
        assertEquals("2.5 MB", PdfFileManager.formatFileSize((2.5 * 1024 * 1024).toLong()))
    }
}
