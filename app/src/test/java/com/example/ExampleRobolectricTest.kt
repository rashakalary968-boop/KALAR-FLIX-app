package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.prefs.AppPreferencesManager
import com.example.data.security.UserSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
    assertEquals("KALAR FLIX", appName)
  }

  @Test
  fun `active non-expired session is valid and expired or blocked is rejected`() {
    val futureIso = java.time.Instant.now().plusSeconds(86_400).toString()
    val pastIso = java.time.Instant.now().minusSeconds(86_400).toString()

    val valid = UserSession(
      token = "tok_123",
      username = "kalar_user",
      status = "active",
      expiresAt = futureIso
    )
    assertTrue(valid.isActiveAndValid())

    val expired = valid.copy(expiresAt = pastIso)
    assertFalse(expired.isActiveAndValid())

    val blocked = valid.copy(status = "blocked")
    assertFalse(blocked.isActiveAndValid())
  }

  @Test
  fun `server url requires https and blocks cleartext or loopback`() {
    assertNull(AppPreferencesManager.normalizeHttpsUrl("http://api.kalarflix.com"))
    assertNull(AppPreferencesManager.normalizeHttpsUrl("https://localhost/api"))
    assertEquals(
      "https://api.kalarflix.com/",
      AppPreferencesManager.normalizeHttpsUrl("https://api.kalarflix.com")
    )
  }
}
