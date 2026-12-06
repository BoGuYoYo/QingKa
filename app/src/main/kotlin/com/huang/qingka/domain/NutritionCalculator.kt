package com.huang.qingka.domain

import kotlin.math.abs
import kotlin.math.round

object NutritionCalculator {

  const val KJ_PER_KCAL = 4.184

  /**
   * Mifflin-St Jeor equation for Basal Metabolic Rate (kcal/day).
   */
  fun bmr(sex: Sex, weightKg: Double, heightCm: Double, age: Int): Double {
    val base = 10.0 * weightKg + 6.25 * heightCm - 5.0 * age
    return when (sex) {
      Sex.MALE -> base + 5.0
      Sex.FEMALE -> base - 161.0
    }.coerceAtLeast(800.0)
  }

  fun tdee(bmr: Double, activity: ActivityLevel): Double = bmr * activity.factor

  /**
   * Recommended daily calorie target with safety lower bounds.
   */
  fun dailyTargetKcal(
    sex: Sex,
    weightKg: Double,
    heightCm: Double,
    age: Int,
    activity: ActivityLevel,
    goal: GoalType,
    manualOverride: Double? = null,
  ): Double {
    if (manualOverride != null && manualOverride >= 500.0) {
      return manualOverride
    }
    val energy = tdee(bmr(sex, weightKg, heightCm, age), activity)
    val raw = when (goal) {
      GoalType.LOSE -> energy - 500.0
      GoalType.KEEP -> energy
      GoalType.GAIN -> energy + 300.0
    }
    val minSafe = if (sex == Sex.FEMALE) 1200.0 else 1500.0
    return raw.coerceAtLeast(minSafe)
  }

  fun dailyTargetForProfile(
    profile: UserProfile,
    currentWeightKg: Double? = null,
    currentYear: Int = java.time.LocalDate.now().year,
  ): Double {
    val weight = currentWeightKg ?: profile.initialWeightKg
    return dailyTargetKcal(
      sex = profile.sex,
      weightKg = weight,
      heightCm = profile.heightCm,
      age = profile.ageAt(currentYear),
      activity = profile.activityLevel,
      goal = profile.goalType,
      manualOverride = profile.manualTargetKcal,
    )
  }

  /**
   * Default macro distribution: 50% Carbs (4 kcal/g), 20% Protein (4 kcal/g), 30% Fat (9 kcal/g).
   */
  fun macroTargets(dailyKcal: Double): MacroTargets {
    val safe = dailyKcal.coerceAtLeast(0.0)
    return MacroTargets(
      carbsGrams = (safe * 0.50) / 4.0,
      proteinGrams = (safe * 0.20) / 4.0,
      fatGrams = (safe * 0.30) / 9.0,
    )
  }

  fun remainingKcal(targetKcal: Double, foodKcal: Double, exerciseKcal: Double): Double =
    targetKcal - foodKcal + exerciseKcal

  fun kcalToKj(kcal: Double): Double = kcal * KJ_PER_KCAL

  /**
   * Computes weight progress ring metrics for losing, gaining, or maintaining weight.
   */
  fun weightProgress(
    initialKg: Double,
    currentKg: Double,
    targetKg: Double,
  ): WeightProgress {
    val totalNeeded = targetKg - initialKg
    return when {
      totalNeeded < -0.01 -> {
        // Goal is losing weight
        val lost = initialKg - currentKg
        val fraction = (lost / abs(totalNeeded)).toFloat().coerceIn(0f, 1f)
        WeightProgress(
          initialKg = initialKg,
          currentKg = currentKg,
          targetKg = targetKg,
          progressFraction = fraction,
          deltaKg = round2(lost),
          subtitle = "已减重(公斤)",
        )
      }
      totalNeeded > 0.01 -> {
        // Goal is gaining weight
        val gained = currentKg - initialKg
        val fraction = (gained / totalNeeded).toFloat().coerceIn(0f, 1f)
        WeightProgress(
          initialKg = initialKg,
          currentKg = currentKg,
          targetKg = targetKg,
          progressFraction = fraction,
          deltaKg = round2(gained),
          subtitle = "已增重(公斤)",
        )
      }
      else -> {
        val diff = currentKg - initialKg
        WeightProgress(
          initialKg = initialKg,
          currentKg = currentKg,
          targetKg = targetKg,
          progressFraction = if (abs(diff) <= 0.5) 1f else (1.0 - (abs(diff) / 5.0)).toFloat().coerceIn(0f, 1f),
          deltaKg = round2(diff),
          subtitle = "较初始(公斤)",
        )
      }
    }
  }

  fun remainingPlanDays(startEpochDay: Long, planDays: Int, todayEpochDay: Long): Int {
    val elapsed = (todayEpochDay - startEpochDay).coerceAtLeast(0L)
    return (planDays - elapsed.toInt()).coerceAtLeast(0)
  }

  fun scaleByGrams(
    oldGrams: Double,
    newGrams: Double,
    kcal: Double,
    protein: Double,
    fat: Double,
    carbs: Double,
  ): ScaledNutrition {
    val safeNew = newGrams.coerceAtLeast(1.0)
    if (oldGrams <= 0.0) {
      return ScaledNutrition(safeNew, kcal, protein, fat, carbs)
    }
    val factor = safeNew / oldGrams
    return ScaledNutrition(
      grams = safeNew,
      kcal = round1(kcal * factor),
      protein = round1(protein * factor),
      fat = round1(fat * factor),
      carbs = round1(carbs * factor),
    )
  }

  private fun round1(v: Double): Double = round(v * 10.0) / 10.0
  private fun round2(v: Double): Double = round(v * 100.0) / 100.0
}
