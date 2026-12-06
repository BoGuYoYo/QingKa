package com.huang.qingka.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.huang.qingka.domain.ActivityLevel
import com.huang.qingka.domain.GoalType
import com.huang.qingka.domain.Sex
import com.huang.qingka.domain.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.profileDataStore by preferencesDataStore(name = "user_profile")

@Singleton
class ProfileStore @Inject constructor(
  @param:ApplicationContext private val context: Context,
) {
  private object Keys {
    val NICKNAME = stringPreferencesKey("nickname")
    val SEX = stringPreferencesKey("sex")
    val BIRTH_YEAR = intPreferencesKey("birth_year")
    val HEIGHT_CM = doublePreferencesKey("height_cm")
    val INITIAL_WEIGHT = doublePreferencesKey("initial_weight_kg")
    val TARGET_WEIGHT = doublePreferencesKey("target_weight_kg")
    val ACTIVITY = stringPreferencesKey("activity_level")
    val GOAL_TYPE = stringPreferencesKey("goal_type")
    val PLAN_START = longPreferencesKey("plan_start_epoch_day")
    val PLAN_DAYS = intPreferencesKey("plan_days")
    val MANUAL_TARGET = doublePreferencesKey("manual_target_kcal")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
  }

  val profileFlow: Flow<UserProfile> = context.profileDataStore.data.map { prefs ->
    val manual = prefs[Keys.MANUAL_TARGET]?.takeIf { it > 0.0 }
    UserProfile(
      nickname = prefs[Keys.NICKNAME] ?: "轻卡用户",
      sex = runCatching { Sex.valueOf(prefs[Keys.SEX] ?: "") }.getOrDefault(Sex.FEMALE),
      birthYear = prefs[Keys.BIRTH_YEAR] ?: 2000,
      heightCm = prefs[Keys.HEIGHT_CM] ?: 165.0,
      initialWeightKg = prefs[Keys.INITIAL_WEIGHT] ?: 55.0,
      targetWeightKg = prefs[Keys.TARGET_WEIGHT] ?: 50.0,
      activityLevel = runCatching { ActivityLevel.valueOf(prefs[Keys.ACTIVITY] ?: "") }
        .getOrDefault(ActivityLevel.LIGHT),
      goalType = runCatching { GoalType.valueOf(prefs[Keys.GOAL_TYPE] ?: "") }
        .getOrDefault(GoalType.LOSE),
      planStartEpochDay = prefs[Keys.PLAN_START] ?: LocalDate.now().toEpochDay(),
      planDays = prefs[Keys.PLAN_DAYS] ?: 60,
      manualTargetKcal = manual,
      onboardingDone = prefs[Keys.ONBOARDING_DONE] ?: false,
    )
  }

  suspend fun save(profile: UserProfile) {
    context.profileDataStore.edit { prefs ->
      prefs[Keys.NICKNAME] = profile.nickname.ifBlank { "轻卡用户" }
      prefs[Keys.SEX] = profile.sex.name
      prefs[Keys.BIRTH_YEAR] = profile.birthYear
      prefs[Keys.HEIGHT_CM] = profile.heightCm
      prefs[Keys.INITIAL_WEIGHT] = profile.initialWeightKg
      prefs[Keys.TARGET_WEIGHT] = profile.targetWeightKg
      prefs[Keys.ACTIVITY] = profile.activityLevel.name
      prefs[Keys.GOAL_TYPE] = profile.goalType.name
      prefs[Keys.PLAN_START] = profile.planStartEpochDay
      prefs[Keys.PLAN_DAYS] = profile.planDays
      if (profile.manualTargetKcal != null && profile.manualTargetKcal >= 500.0) {
        prefs[Keys.MANUAL_TARGET] = profile.manualTargetKcal
      } else {
        prefs.remove(Keys.MANUAL_TARGET)
      }
      prefs[Keys.ONBOARDING_DONE] = profile.onboardingDone
    }
  }
}
