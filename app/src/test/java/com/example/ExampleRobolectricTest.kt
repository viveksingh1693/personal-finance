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
    assertEquals("Personal Finance AI", appName)
  }

  @Test
  fun `test budget limits calculation`() {
    val limit = 1000.0
    
    // Scenario 1: Not approaching (spent 700, 70%)
    val spent1 = 700.0
    val ratio1 = spent1 / limit
    val approaching1 = ratio1 >= 0.85 && spent1 <= limit
    val exceeded1 = spent1 > limit
    assertEquals(false, approaching1)
    assertEquals(false, exceeded1)

    // Scenario 2: Approaching (spent 860, 86%)
    val spent2 = 860.0
    val ratio2 = spent2 / limit
    val approaching2 = ratio2 >= 0.85 && spent2 <= limit
    val exceeded2 = spent2 > limit
    assertEquals(true, approaching2)
    assertEquals(false, exceeded2)

    // Scenario 3: Exceeded (spent 1100, 110%)
    val spent3 = 1100.0
    val ratio3 = spent3 / limit
    val approaching3 = ratio3 >= 0.85 && spent3 <= limit
    val exceeded3 = spent3 > limit
    assertEquals(false, approaching3)
    assertEquals(true, exceeded3)
  }
}
