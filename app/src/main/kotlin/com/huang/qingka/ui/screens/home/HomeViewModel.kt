package com.huang.qingka.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huang.qingka.data.db.ExerciseEntry
import com.huang.qingka.data.db.FoodEntry
import com.huang.qingka.data.db.MealSubItem
import com.huang.qingka.data.db.MealSubItemsCodec
import com.huang.qingka.data.db.WeightEntry
import com.huang.qingka.data.prefs.AiConfig
import com.huang.qingka.data.prefs.AiConfigStore
import com.huang.qingka.data.prefs.ProfileStore
import com.huang.qingka.data.repo.DiaryRepository
import com.huang.qingka.data.repo.WeightRepository
import com.huang.qingka.data.util.ImageCompressor
import com.huang.qingka.domain.FoodSource
import com.huang.qingka.domain.MacroTargets
import com.huang.qingka.domain.MealType
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.domain.UserProfile
import com.huang.qingka.domain.WeightProgress
import com.huang.qingka.ui.components.FoodDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class HomeUiState(
  val selectedEpochDay: Long = LocalDate.now().toEpochDay(),
  val todayEpochDay: Long = LocalDate.now().toEpochDay(),
  val profile: UserProfile = UserProfile(),
  val aiConfig: AiConfig = AiConfig(),
  val hideWeightNumbers: Boolean = false,
  val foods: List<FoodEntry> = emptyList(),
  val exercises: List<ExerciseEntry> = emptyList(),
  val weightsDesc: List<WeightEntry> = emptyList(),
  val targetKcal: Double = 1800.0,
  val foodKcal: Double = 0.0,
  val exerciseKcal: Double = 0.0,
  val remainingKcal: Double = 1800.0,
  val carbsGrams: Double = 0.0,
  val proteinGrams: Double = 0.0,
  val fatGrams: Double = 0.0,
  val macroTargets: MacroTargets = MacroTargets(225.0, 90.0, 60.0),
  val weightProgress: WeightProgress = WeightProgress(55.0, 55.0, 50.0, 0f, 0.0, "已减重(公斤)"),
  val remainingPlanDays: Int = 60,
  val latestWeight: WeightEntry? = null,
) {
  val isToday: Boolean get() = selectedEpochDay == todayEpochDay
  val foodsByMeal: Map<MealType, List<FoodEntry>>
    get() = MealType.entries.associateWith { m -> foods.filter { it.meal == m } }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
  private val diaryRepository: DiaryRepository,
  private val weightRepository: WeightRepository,
  private val profileStore: ProfileStore,
  private val aiConfigStore: AiConfigStore,
  private val imageCompressor: ImageCompressor,
) : ViewModel() {

  private val todayFlow = MutableStateFlow(LocalDate.now().toEpochDay())
  private val selectedDayFlow = MutableStateFlow(todayFlow.value)
  private val hideWeightFlow = MutableStateFlow(false)

  init {
    viewModelScope.launch {
      while (currentCoroutineContext().isActive) {
        syncToday()
        delay(30_000L)
      }
    }
  }

  fun syncToday() {
    val nowDay = LocalDate.now().toEpochDay()
    val prevToday = todayFlow.value
    if (nowDay != prevToday) {
      if (selectedDayFlow.value == prevToday) {
        selectedDayFlow.value = nowDay
      }
      todayFlow.value = nowDay
    }
  }

  private val dayDataFlow = combine(
    selectedDayFlow,
    todayFlow,
  ) { selected, today -> selected to today }.flatMapLatest { (day, today) ->
    combine(
      diaryRepository.observeFoodsByDay(day),
      diaryRepository.observeExercisesByDay(day),
    ) { foods, exercises -> Quad(day, today, foods, exercises) }
  }

  private data class Quad(
    val day: Long,
    val today: Long,
    val foods: List<FoodEntry>,
    val exercises: List<ExerciseEntry>,
  )

  val uiState: StateFlow<HomeUiState> = combine(
    dayDataFlow,
    profileStore.profileFlow,
    aiConfigStore.configFlow,
    weightRepository.observeAllDesc(),
    hideWeightFlow,
  ) { (day, today, foods, exercises), profile, aiConfig, weightsDesc, hideWeight ->
    val latestWeight = weightsDesc.firstOrNull()
    val currentKg = latestWeight?.kg ?: profile.initialWeightKg
    val targetKcal = NutritionCalculator.dailyTargetForProfile(profile, currentKg)
    val foodKcal = foods.sumOf { it.kcal }
    val exerciseKcal = exercises.sumOf { it.kcal }
    val remaining = NutritionCalculator.remainingKcal(targetKcal, foodKcal, exerciseKcal)
    val macroTargets = NutritionCalculator.macroTargets(targetKcal)
    val weightProg = NutritionCalculator.weightProgress(
      initialKg = profile.initialWeightKg,
      currentKg = currentKg,
      targetKg = profile.targetWeightKg,
    )
    val planRemaining = NutritionCalculator.remainingPlanDays(
      startEpochDay = profile.planStartEpochDay,
      planDays = profile.planDays,
      todayEpochDay = today,
    )

    HomeUiState(
      selectedEpochDay = day,
      todayEpochDay = today,
      profile = profile,
      aiConfig = aiConfig,
      hideWeightNumbers = hideWeight,
      foods = foods,
      exercises = exercises,
      weightsDesc = weightsDesc,
      targetKcal = targetKcal,
      foodKcal = foodKcal,
      exerciseKcal = exerciseKcal,
      remainingKcal = remaining,
      carbsGrams = foods.sumOf { it.carbs },
      proteinGrams = foods.sumOf { it.protein },
      fatGrams = foods.sumOf { it.fat },
      macroTargets = macroTargets,
      weightProgress = weightProg,
      remainingPlanDays = planRemaining,
      latestWeight = latestWeight,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = HomeUiState(),
  )

  fun previousDay() {
    selectedDayFlow.value -= 1L
  }

  fun nextDay() {
    syncToday()
    val today = todayFlow.value
    if (selectedDayFlow.value < today) {
      selectedDayFlow.value += 1L
    }
  }

  fun jumpToToday() {
    syncToday()
    selectedDayFlow.value = todayFlow.value
  }

  fun toggleHideWeight() {
    hideWeightFlow.value = !hideWeightFlow.value
  }

  fun addManualFood(draft: FoodDraft) {
    viewModelScope.launch {
      diaryRepository.addFood(
        FoodEntry(
          epochDay = selectedDayFlow.value,
          meal = draft.meal,
          name = draft.name,
          grams = draft.grams,
          kcal = draft.kcal,
          protein = draft.protein,
          fat = draft.fat,
          carbs = draft.carbs,
          source = FoodSource.MANUAL,
        ),
      )
    }
  }

  fun updateFood(existing: FoodEntry, draft: FoodDraft) {
    viewModelScope.launch {
      diaryRepository.updateFood(
        existing.copy(
          meal = draft.meal,
          name = draft.name,
          grams = draft.grams,
          kcal = draft.kcal,
          protein = draft.protein,
          fat = draft.fat,
          carbs = draft.carbs,
          subItemsJson = if (existing.decodedSubItems().size <= 1) {
            MealSubItemsCodec.encode(
              listOf(
                MealSubItem(
                  name = draft.name,
                  grams = draft.grams,
                  kcal = draft.kcal,
                  protein = draft.protein,
                  fat = draft.fat,
                  carbs = draft.carbs,
                ),
              ),
            )
          } else {
            existing.subItemsJson
          },
        ),
      )
    }
  }

  fun updateMealEntrySubItems(existing: FoodEntry, meal: MealType, items: List<MealSubItem>) {
    viewModelScope.launch {
      if (items.isEmpty()) {
        val orphanedPhoto = diaryRepository.deleteFood(existing.id)
        imageCompressor.deletePhotoIfOwned(orphanedPhoto)
      } else {
        diaryRepository.updateFood(
          existing.copy(
            meal = meal,
            name = MealSubItemsCodec.buildMealTitle(items),
            grams = items.sumOf { it.grams },
            kcal = items.sumOf { it.kcal },
            protein = items.sumOf { it.protein },
            fat = items.sumOf { it.fat },
            carbs = items.sumOf { it.carbs },
            subItemsJson = MealSubItemsCodec.encode(items),
          ),
        )
      }
    }
  }

  fun deleteFood(id: Long) {
    viewModelScope.launch {
      val orphanedPhoto = diaryRepository.deleteFood(id)
      imageCompressor.deletePhotoIfOwned(orphanedPhoto)
    }
  }

  fun addExercise(name: String, kcal: Double) {
    viewModelScope.launch {
      diaryRepository.addExercise(
        ExerciseEntry(
          epochDay = selectedDayFlow.value,
          name = name.trim().ifBlank { "运动消耗" },
          kcal = kcal.coerceAtLeast(0.0),
        ),
      )
    }
  }

  fun deleteExercise(id: Long) {
    viewModelScope.launch {
      diaryRepository.deleteExercise(id)
    }
  }

  fun addWeight(kg: Double) {
    viewModelScope.launch {
      weightRepository.addWeight(selectedDayFlow.value, kg.coerceIn(20.0, 300.0))
    }
  }

  fun deleteWeight(id: Long) {
    viewModelScope.launch {
      weightRepository.deleteWeight(id)
    }
  }
}
