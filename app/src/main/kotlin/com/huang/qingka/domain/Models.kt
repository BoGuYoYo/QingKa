package com.huang.qingka.domain

import java.time.LocalDate

enum class MealType(val label: String) {
  BREAKFAST("早餐"),
  LUNCH("午餐"),
  DINNER("晚餐"),
  SNACK("加餐"),
  TREATS("零食"),
}

enum class FoodSource {
  AI,
  MANUAL,
}

enum class Sex(val label: String) {
  FEMALE("女"),
  MALE("男"),
}

enum class ActivityLevel(val label: String, val desc: String, val factor: Double) {
  SEDENTARY("久坐办公", "日常伏案，较少运动", 1.2),
  LIGHT("轻度活动", "每周运动 1~3 次", 1.375),
  MODERATE("中度活动", "每周运动 3~5 次", 1.55),
  ACTIVE("高度活跃", "每周运动 6-7 次", 1.725),
}

enum class GoalType(val label: String, val desc: String) {
  LOSE("健康减脂", "每日制造约 500 千卡热量缺口"),
  KEEP("保持体重", "维持每日热量收支平衡"),
  GAIN("增肌增重", "每日增加约 300 千卡热量盈余"),
}

data class UserProfile(
  val nickname: String = "轻卡用户",
  val sex: Sex = Sex.FEMALE,
  val birthYear: Int = 2000,
  val heightCm: Double = 165.0,
  val initialWeightKg: Double = 55.0,
  val targetWeightKg: Double = 50.0,
  val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
  val goalType: GoalType = GoalType.LOSE,
  val planStartEpochDay: Long = LocalDate.now().toEpochDay(),
  val planDays: Int = 60,
  val manualTargetKcal: Double? = null,
  val onboardingDone: Boolean = false,
) {
  fun ageAt(currentYear: Int = LocalDate.now().year): Int =
    (currentYear - birthYear).coerceIn(10, 100)
}

data class MacroTargets(
  val carbsGrams: Double,
  val proteinGrams: Double,
  val fatGrams: Double,
)

data class WeightProgress(
  val initialKg: Double,
  val currentKg: Double,
  val targetKg: Double,
  val progressFraction: Float,
  val deltaKg: Double,
  val subtitle: String,
)

data class ScaledNutrition(
  val grams: Double,
  val kcal: Double,
  val protein: Double,
  val fat: Double,
  val carbs: Double,
)
