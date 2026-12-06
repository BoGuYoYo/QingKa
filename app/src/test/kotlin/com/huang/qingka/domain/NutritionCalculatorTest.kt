package com.huang.qingka.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class NutritionCalculatorTest {

  @Test
  fun bmrMatchesMifflinStJeorForMaleAndFemale() {
    // Male: 10*70 + 6.25*175 - 5*28 + 5 = 700 + 1093.75 - 140 + 5 = 1658.75
    assertEquals(1658.75, NutritionCalculator.bmr(Sex.MALE, 70.0, 175.0, 28), 0.01)
    // Female: 10*55 + 6.25*165 - 5*25 - 161 = 550 + 1031.25 - 125 - 161 = 1295.25
    assertEquals(1295.25, NutritionCalculator.bmr(Sex.FEMALE, 55.0, 165.0, 25), 0.01)
  }

  @Test
  fun dailyTargetAppliesSafetyFloorAndGoalAdjustment() {
    // Small female sedentary lose weight should hit 1200 safety floor
    val targetFemale = NutritionCalculator.dailyTargetKcal(
      sex = Sex.FEMALE,
      weightKg = 45.0,
      heightCm = 155.0,
      age = 30,
      activity = ActivityLevel.SEDENTARY,
      goal = GoalType.LOSE,
    )
    assertEquals(1200.0, targetFemale, 0.01)

    // Small male sedentary lose weight should hit 1500 safety floor
    val targetMale = NutritionCalculator.dailyTargetKcal(
      sex = Sex.MALE,
      weightKg = 52.0,
      heightCm = 165.0,
      age = 35,
      activity = ActivityLevel.SEDENTARY,
      goal = GoalType.LOSE,
    )
    assertEquals(1500.0, targetMale, 0.01)

    // Manual override respected
    val manual = NutritionCalculator.dailyTargetKcal(
      sex = Sex.FEMALE,
      weightKg = 55.0,
      heightCm = 165.0,
      age = 25,
      activity = ActivityLevel.LIGHT,
      goal = GoalType.LOSE,
      manualOverride = 1850.0,
    )
    assertEquals(1850.0, manual, 0.01)
  }

  @Test
  fun weightProgressWorksForLosingAndGaining() {
    // Losing: 60 -> 55, current 57.5 => 50% progress, delta = 2.5
    val lose = NutritionCalculator.weightProgress(initialKg = 60.0, currentKg = 57.5, targetKg = 55.0)
    assertEquals(0.5f, lose.progressFraction, 0.001f)
    assertEquals(2.5, lose.deltaKg, 0.01)
    assertEquals("已减重(公斤)", lose.subtitle)

    // Gaining: 48 -> 52, current 50 => 50% progress, delta = 2.0
    val gain = NutritionCalculator.weightProgress(initialKg = 48.0, currentKg = 50.0, targetKg = 52.0)
    assertEquals(0.5f, gain.progressFraction, 0.001f)
    assertEquals(2.0, gain.deltaKg, 0.01)
    assertEquals("已增重(公斤)", gain.subtitle)

    // Exceeding target clamps progress at 1.0
    val exceeded = NutritionCalculator.weightProgress(initialKg = 48.0, currentKg = 53.0, targetKg = 52.0)
    assertEquals(1.0f, exceeded.progressFraction, 0.001f)
  }

  @Test
  fun remainingCaloriesAndKjConversion() {
    assertEquals(1512.0, NutritionCalculator.remainingKcal(1994.0, 482.0, 0.0), 0.01)
    assertEquals(1712.0, NutritionCalculator.remainingKcal(1994.0, 482.0, 200.0), 0.01)
    assertEquals(418.4, NutritionCalculator.kcalToKj(100.0), 0.01)
  }

  @Test
  fun scaleByGramsScalesProportionally() {
    val scaled = NutritionCalculator.scaleByGrams(
      oldGrams = 100.0,
      newGrams = 200.0,
      kcal = 116.0,
      protein = 2.6,
      fat = 0.3,
      carbs = 25.9,
    )
    assertEquals(200.0, scaled.grams, 0.01)
    assertEquals(232.0, scaled.kcal, 0.1)
    assertEquals(5.2, scaled.protein, 0.1)
    assertEquals(0.6, scaled.fat, 0.1)
    assertEquals(51.8, scaled.carbs, 0.1)
  }
}
