package com.example

import android.app.Application
import android.content.Context
import androidx.compose.material3.DrawerValue
import androidx.test.core.app.ApplicationProvider
import com.example.viewmodel.MusicViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    assertEquals("Naasir Music", appName)
  }

  @Test
  fun `verify navigation drawer isDrawerOpen boolean is false initially`() {
    val application = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = MusicViewModel(application)

    // Verify initial drawer state is false / closed
    assertFalse("isDrawerOpen must initially be false", viewModel.isDrawerOpen.value)
    assertFalse("uiState.isDrawerOpen must initially be false", viewModel.uiState.value.isDrawerOpen)

    // Test opening drawer
    viewModel.openDrawer()
    assertTrue("isDrawerOpen must be true when opened", viewModel.isDrawerOpen.value)

    // Test closing drawer
    viewModel.closeDrawer()
    assertFalse("isDrawerOpen must be false when closed", viewModel.isDrawerOpen.value)
  }

  @Test
  fun `verify drawer stays closed on tab selection and category changes`() {
    val application = ApplicationProvider.getApplicationContext<Application>()
    val viewModel = MusicViewModel(application)

    // Ensure tab selection does not open drawer
    viewModel.selectTab(com.example.viewmodel.AppTab.NOW_PLAYING)
    assertFalse(viewModel.isDrawerOpen.value)

    viewModel.selectTab(com.example.viewmodel.AppTab.ALL_SONGS)
    assertFalse(viewModel.isDrawerOpen.value)

    viewModel.setActiveCategory(com.example.model.LibraryCategory.ALBUMS)
    assertFalse(viewModel.isDrawerOpen.value)

    // Explicit close Drawer ensures state remains false
    viewModel.closeDrawer()
    assertFalse(viewModel.isDrawerOpen.value)
  }

  @Test
  fun `verify CloudPartySyncManager initialization`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val manager = com.example.sync.CloudPartySyncManager.getInstance(context)
    org.junit.Assert.assertNotNull(manager)
    org.junit.Assert.assertFalse(manager.cloudState.value.isHostingCloud)
    org.junit.Assert.assertFalse(manager.cloudState.value.isJoinedCloud)
  }

  @Test
  fun `verify MainActivity onCreate and launch`() {
    val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
    org.junit.Assert.assertNotNull(controller.get())
  }
}
