package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.ColorFilterPreset
import com.example.data.CropAspectPreset
import com.example.data.ManualAdjustments
import com.example.utils.BitmapStudioEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read app name from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("AI Photo Studio", appName)
    }

    @Test
    fun `manual adjustments crop and rotate dimensions`() = runTest {
        val source = Bitmap.createBitmap(200, 100, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.CYAN)
        }
        val adjusted = BitmapStudioEngine.applyManualAdjustments(
            source = source,
            adjustments = ManualAdjustments(
                rotationDegrees = 90,
                cropPreset = CropAspectPreset.SQUARE,
                filterPreset = ColorFilterPreset.VIVID
            ),
            forPreview = false
        )
        assertEquals(adjusted.width, adjusted.height)
    }
}
