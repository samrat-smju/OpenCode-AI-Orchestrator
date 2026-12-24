package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.security.KeystoreCrypto
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("OpenCode AI Orchestrator", appName)
  }

  @Test
  fun `reject legacy fixed test-key ciphertext`() {
    assertEquals("", KeystoreCrypto().decrypt("jvm1:legacy-test-value"))
  }
}
