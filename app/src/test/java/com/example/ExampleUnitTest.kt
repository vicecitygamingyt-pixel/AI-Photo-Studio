package com.example

import com.example.data.ColorFilterPreset
import com.example.data.ExportFormat
import com.example.data.GeneratorAspectRatio
import com.example.data.GeneratorStyle
import com.example.data.ManualAdjustments
import com.example.data.StudioSamplePhotos
import com.example.firebase.FirebaseManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun `manual adjustments default flag behaves accurately`() {
        val defaults = ManualAdjustments()
        assertTrue(defaults.isDefault)

        val modified = defaults.copy(filterPreset = ColorFilterPreset.VIVID)
        assertFalse(modified.isDefault)
    }

    @Test
    fun `generator styles and ratios cover expected options`() {
        assertEquals(8, GeneratorStyle.entries.size)
        assertEquals(5, GeneratorAspectRatio.entries.size)
        assertEquals("png", ExportFormat.PNG.extension)
        assertEquals("jpg", ExportFormat.JPG.extension)
        assertEquals(2, StudioSamplePhotos.size)
    }

    @Test
    fun `application id matches configured firebase android package`() {
        assertEquals("com.aistudio.photostudio.xkqmwz", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun `firebase manager verification rejects uninitialized access`() {
        assertFalse(FirebaseManager.isFirebaseInitialized(null))
        assertNull(FirebaseManager.getAuthOrNull(null))
        assertNull(FirebaseManager.getFirestoreOrNull(null))
        assertThrows(IllegalStateException::class.java) {
            FirebaseManager.auth
        }
        assertThrows(IllegalStateException::class.java) {
            FirebaseManager.firestore
        }
    }
}
