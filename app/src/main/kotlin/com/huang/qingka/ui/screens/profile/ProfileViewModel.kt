package com.huang.qingka.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huang.qingka.data.prefs.AiConfig
import com.huang.qingka.data.prefs.AiConfigStore
import com.huang.qingka.data.prefs.ProfileStore
import com.huang.qingka.data.repo.WeightRepository
import com.huang.qingka.domain.MacroTargets
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.domain.UserProfile
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProfileUiState(
  val loaded: Boolean = false,
  val profile: UserProfile = UserProfile(),
  val aiConfig: AiConfig = AiConfig(),
  val currentWeightKg: Double = 55.0,
  val bmr: Double = 1300.0,
  val tdee: Double = 1800.0,
  val dailyTargetKcal: Double = 1400.0,
  val macroTargets: MacroTargets = MacroTargets(175.0, 70.0, 46.7),
  val bmi: Double = 20.2,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
  private val profileStore: ProfileStore,
  private val aiConfigStore: AiConfigStore,
  private val weightRepository: WeightRepository,
) : ViewModel() {

  val uiState: StateFlow<ProfileUiState> = combine(
    profileStore.profileFlow,
    aiConfigStore.configFlow,
    weightRepository.observeLatest(),
  ) { profile, aiConfig, latestWeight ->
    val currentKg = latestWeight?.kg ?: profile.initialWeightKg
    val age = profile.ageAt()
    val bmr = NutritionCalculator.bmr(profile.sex, currentKg, profile.heightCm, age)
    val tdee = NutritionCalculator.tdee(bmr, profile.activityLevel)
    val target = NutritionCalculator.dailyTargetForProfile(profile, currentKg)
    val macros = NutritionCalculator.macroTargets(target)
    val hMeters = (profile.heightCm / 100.0).coerceAtLeast(0.5)
    val bmi = currentKg / (hMeters * hMeters)

    ProfileUiState(
      loaded = true,
      profile = profile,
      aiConfig = aiConfig,
      currentWeightKg = currentKg,
      bmr = bmr,
      tdee = tdee,
      dailyTargetKcal = target,
      macroTargets = macros,
      bmi = bmi,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = ProfileUiState(),
  )

  fun saveProfile(updated: UserProfile, seedInitialWeightIfEmpty: Boolean = false, onDone: () -> Unit = {}) {
    viewModelScope.launch {
      profileStore.save(updated)
      if (seedInitialWeightIfEmpty) {
        val existing = weightRepository.observeLatest().first()
        if (existing == null) {
          weightRepository.addWeight(LocalDate.now().toEpochDay(), updated.initialWeightKg)
        }
      }
      onDone()
    }
  }
}
