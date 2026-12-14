package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
    assertEquals("MikroTik Manager", appName)
  }

  @Test
  fun `launch MainActivity`() {
    val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
    org.junit.Assert.assertNotNull(controller.get())
  }

  @Test
  fun `pinned login persists across repository instances and clears on logout`() = kotlinx.coroutines.runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    context.getSharedPreferences("mikrotik_pinned_auth", Context.MODE_PRIVATE)
      .edit()
      .clear()
      .commit()
    context.deleteDatabase("mikrotik_manager.db")
    val repo1 = com.example.network.MikroTikRepository(context)
    val testPassword = java.util.UUID.randomUUID().toString()
    org.junit.Assert.assertFalse(repo1.hasSavedLogin.value)

    val cfg = com.example.model.RouterConfig(
      name = "شبكتي الرئيسية",
      host = "192.168.88.10",
      port = 8728,
      username = "manager",
      password = testPassword,
      version = "v5.21",
      connectionType = "API"
    )
    repo1.updateConfigAndConnect(cfg, pinLogin = true)

    val repo2 = com.example.network.MikroTikRepository(context)
    org.junit.Assert.assertTrue(repo2.hasSavedLogin.value)
    assertEquals("192.168.88.10", repo2.currentConfig.value.host)
    assertEquals("manager", repo2.currentConfig.value.username)
    assertEquals(testPassword, repo2.currentConfig.value.password)
    assertEquals(8728, repo2.currentConfig.value.port)

    repo2.logoutAndClearPinnedLogin()
    val repo3 = com.example.network.MikroTikRepository(context)
    org.junit.Assert.assertFalse(repo3.hasSavedLogin.value)
  }
}
