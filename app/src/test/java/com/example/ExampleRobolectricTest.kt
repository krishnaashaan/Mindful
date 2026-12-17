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
    assertEquals("Mindful", appName)
  }

  @Test
  fun `level calculator progresses monotonically with xp`() {
    val start = com.example.domain.model.LevelCalculator.fromXp(0)
    assertEquals(1, start.level)
    val mid = com.example.domain.model.LevelCalculator.fromXp(1240)
    assertEquals(8, mid.level)
    assertEquals("Digital Explorer", mid.title)
  }
}
