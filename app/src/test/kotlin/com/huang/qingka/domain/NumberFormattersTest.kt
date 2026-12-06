package com.huang.qingka.domain

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberFormattersTest {

  @Test
  fun parsesCommaAndDotDecimalsReliably() {
    assertEquals(72.5, "72.5".toInputDoubleOrNull()!!, 0.0001)
    assertEquals(72.5, " 72,5 ".toInputDoubleOrNull()!!, 0.0001)
    assertEquals(0.4, "0,4".toInputDoubleOrNull()!!, 0.0001)
    assertNull("abc".toInputDoubleOrNull())
  }

  @Test
  fun formatsWithDotRegardlessOfSystemLocale() {
    val previous = Locale.getDefault()
    try {
      Locale.setDefault(Locale.GERMANY)
      assertEquals("72.5", 72.5.formatFixed1())
      assertEquals("50.25", 50.25.formatFixed2())
    } finally {
      Locale.setDefault(previous)
    }
  }
}
