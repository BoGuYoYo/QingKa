package com.huang.qingka.ui.screens.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huang.qingka.data.prefs.ProfileStore
import com.huang.qingka.data.repo.DiaryRepository
import com.huang.qingka.data.repo.WeightRepository
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.ui.components.DayBarPoint
import com.huang.qingka.ui.components.WeightChartPoint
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

enum class StatsPeriod(val label: String, val days: Int) {
  WEEK("近 7 天", 7),
  MONTH("近 30 天", 30),
}

data class StatsUiState(
  val period: StatsPeriod = StatsPeriod.WEEK,
  val targetKcal: Double = 1800.0,
  val targetWeightKg: Double = 50.0,
  val dayBars: List<DayBarPoint> = emptyList(),
  val dayFullLabels: List<String> = emptyList(),
  val selectedBarIndex: Int = 0,
  val avgDailyKcal: Double = 0.0,
  val recordedDays: Int = 0,
  val onTargetDays: Int = 0,
  val avgCarbs: Double = 0.0,
  val avgProtein: Double = 0.0,
  val avgFat: Double = 0.0,
  val weightPoints: List<WeightChartPoint> = emptyList(),
  val weightDeltaKg: Double? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel @Inject constructor(
  private val diaryRepository: DiaryRepository,
  private val weightRepository: WeightRepository,
  private val profileStore: ProfileStore,
) : ViewModel() {

  private val periodFlow = MutableStateFlow(StatsPeriod.WEEK)
  private val todayFlow = MutableStateFlow(LocalDate.now().toEpochDay())
  private val selectedIndexFlow = MutableStateFlow<Int?>(null)

  init {
    viewModelScope.launch {
      while (currentCoroutineContext().isActive) {
        syncToday()
        delay(30_000L)
      }
    }
  }

  fun syncToday() {
    val today = LocalDate.now().toEpochDay()
    if (todayFlow.value != today) {
      todayFlow.value = today
      selectedIndexFlow.value = null
    }
  }

  private val rangeDataFlow = combine(
    periodFlow,
    todayFlow,
  ) { period, today -> period to today }.flatMapLatest { (period, today) ->
    val start = today - (period.days - 1)
    combine(
      diaryRepository.observeFoodsInRange(start, today),
      weightRepository.observeRangeAsc(start, today),
    ) { foods, weights -> Triple(period, start to today, foods to weights) }
  }

  val uiState: StateFlow<StatsUiState> = combine(
    rangeDataFlow,
    profileStore.profileFlow,
    weightRepository.observeLatest(),
    selectedIndexFlow,
  ) { (period, range, lists), profile, latestWeight, selectedIdx ->
    val (startDay, endDay) = range
    val (foods, weights) = lists
    val currentKg = latestWeight?.kg ?: profile.initialWeightKg
    val targetKcal = NutritionCalculator.dailyTargetForProfile(profile, currentKg)

    val byDay = foods.groupBy { it.epochDay }
    val bars = mutableListOf<DayBarPoint>()
    val fullLabels = mutableListOf<String>()

    var recordedDays = 0
    var onTargetDays = 0
    var sumKcal = 0.0
    var sumCarbs = 0.0
    var sumProtein = 0.0
    var sumFat = 0.0

    for (d in startDay..endDay) {
      val date = LocalDate.ofEpochDay(d)
      val dayFoods = byDay[d].orEmpty()
      val kcal = dayFoods.sumOf { it.kcal }
      val shortLabel = if (period == StatsPeriod.WEEK) {
        "${date.monthValue}/${date.dayOfMonth}"
      } else {
        "${date.dayOfMonth}日"
      }
      bars += DayBarPoint(label = shortLabel, kcal = kcal)
      fullLabels += "${date.monthValue}月${date.dayOfMonth}日"

      if (dayFoods.isNotEmpty()) {
        recordedDays++
        sumKcal += kcal
        sumCarbs += dayFoods.sumOf { it.carbs }
        sumProtein += dayFoods.sumOf { it.protein }
        sumFat += dayFoods.sumOf { it.fat }
        if (kcal <= targetKcal * 1.05) {
          onTargetDays++
        }
      }
    }

    val denom = recordedDays.coerceAtLeast(1)
    val weightByDay = weights.groupBy { it.epochDay }.mapValues { it.value.last().kg }
    val weightPoints = weightByDay.entries.sortedBy { it.key }.map { (d, kg) ->
      val dt = LocalDate.ofEpochDay(d)
      WeightChartPoint(label = "${dt.monthValue}/${dt.dayOfMonth}", kg = kg)
    }
    val delta = if (weightPoints.size >= 2) {
      weightPoints.last().kg - weightPoints.first().kg
    } else {
      null
    }

    val safeIndex = (selectedIdx ?: (bars.lastIndex)).coerceIn(0, (bars.size - 1).coerceAtLeast(0))

    StatsUiState(
      period = period,
      targetKcal = targetKcal,
      targetWeightKg = profile.targetWeightKg,
      dayBars = bars,
      dayFullLabels = fullLabels,
      selectedBarIndex = safeIndex,
      avgDailyKcal = if (recordedDays > 0) sumKcal / denom else 0.0,
      recordedDays = recordedDays,
      onTargetDays = onTargetDays,
      avgCarbs = if (recordedDays > 0) sumCarbs / denom else 0.0,
      avgProtein = if (recordedDays > 0) sumProtein / denom else 0.0,
      avgFat = if (recordedDays > 0) sumFat / denom else 0.0,
      weightPoints = weightPoints,
      weightDeltaKg = delta,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = StatsUiState(),
  )

  fun selectPeriod(period: StatsPeriod) {
    periodFlow.value = period
    selectedIndexFlow.value = null
  }

  fun selectBar(index: Int) {
    selectedIndexFlow.value = index
  }
}
