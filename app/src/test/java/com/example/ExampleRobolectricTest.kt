package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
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
  fun `app identity and bundled offline assets exist`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    assertEquals("HABITX", context.getString(R.string.app_name))
    assertEquals("CREATE BY PXE SURYA", context.getString(R.string.creator_credit))
    assertEquals("com.pxesurya.habitx", context.packageName)

    val rootAssets = context.assets.list("")?.toSet().orEmpty()
    assertTrue("index.html missing", rootAssets.contains("index.html"))
    assertTrue("habitx_logo.png missing", rootAssets.contains("habitx_logo.png"))

    val fontAssets = context.assets.list("fonts")?.toSet().orEmpty()
    assertTrue("inter.ttf missing", fontAssets.contains("inter.ttf"))
  }
}
