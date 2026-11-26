package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.SubscriptionTier
import com.example.data.model.UserRole
import com.example.data.model.WatchHistoryEntry
import com.example.data.preferences.stringsForLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches NatakBox OTT`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("NatakBox OTT", appName)
    }

    @Test
    fun `bilingual strings switch between English and Hindi`() {
        val en = stringsForLanguage("en")
        val hi = stringsForLanguage("hi")
        assertEquals("NATAKBOX OTT", en.brandName)
        assertEquals("नाटकबॉक्स ओटीटी", hi.brandName)
        assertTrue(hi.signInWithGoogle.contains("Google"))
    }

    @Test
    fun `models safely fall back on unknown enum values and compute watch progress`() {
        assertEquals(UserRole.USER, UserRole.fromRaw("UNKNOWN_ROLE"))
        assertEquals(UserRole.SUPER_ADMIN, UserRole.fromRaw("SUPER_ADMIN"))
        assertEquals(SubscriptionTier.FREE, SubscriptionTier.fromRaw("LEGACY"))

        val entry = WatchHistoryEntry(progressSeconds = 300L, durationSeconds = 1200L)
        assertEquals(0.25f, entry.progressFraction, 0.001f)
    }
}
