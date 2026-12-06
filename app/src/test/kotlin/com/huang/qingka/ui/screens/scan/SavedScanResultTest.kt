package com.huang.qingka.ui.screens.scan

import com.huang.qingka.data.ai.AnalyzedFood
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedScanResultTest {

  private val json = Json { ignoreUnknownKeys = true }

  @Test
  fun savedScanResultRoundTripsCleanlyForProcessDeathRestore() {
    val original = SavedScanResult(
      photoPath = "/data/user/0/com.huang.qingka/files/photos/meal_1.jpg",
      items = listOf(
        AnalyzedFood(
          localId = "item-1",
          name = "红烧牛肉面",
          grams = 450.0,
          kcal = 580.0,
          protein = 28.0,
          fat = 16.0,
          carbs = 78.0,
          confidence = 0.85,
        ),
      ),
      aiNote = "面条碳水较高，建议少喝汤",
      elapsedMs = 2340L,
    )
    val encoded = json.encodeToString(original)
    val decoded = json.decodeFromString<SavedScanResult>(encoded)
    assertEquals(original, decoded)
  }
}
