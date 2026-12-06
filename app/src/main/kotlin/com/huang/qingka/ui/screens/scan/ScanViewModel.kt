package com.huang.qingka.ui.screens.scan

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huang.qingka.data.ai.AiException
import com.huang.qingka.data.ai.AiVisionClient
import com.huang.qingka.data.ai.AnalyzedFood
import com.huang.qingka.data.db.FoodEntry
import com.huang.qingka.data.db.MealSubItem
import com.huang.qingka.data.db.MealSubItemsCodec
import com.huang.qingka.data.prefs.AiConfig
import com.huang.qingka.data.prefs.AiConfigStore
import com.huang.qingka.data.repo.DiaryRepository
import com.huang.qingka.data.util.ImageCompressor
import com.huang.qingka.domain.FoodSource
import com.huang.qingka.domain.MealType
import com.huang.qingka.domain.NutritionCalculator
import com.huang.qingka.ui.components.FoodDraft
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

sealed interface ScanPhase {
  data object Idle : ScanPhase
  data class Analyzing(val photoPath: String, val modelName: String) : ScanPhase
  data class Result(
    val photoPath: String,
    val items: List<AnalyzedFood>,
    val aiNote: String,
    val elapsedMs: Long,
  ) : ScanPhase
  data class Error(
    val photoPath: String?,
    val message: String,
    val detail: String?,
  ) : ScanPhase
  data object Saved : ScanPhase
}

@Serializable
internal data class SavedScanResult(
  val photoPath: String,
  val items: List<AnalyzedFood>,
  val aiNote: String,
  val elapsedMs: Long,
)

data class ScanUiState(
  val epochDay: Long = LocalDate.now().toEpochDay(),
  val selectedMeal: MealType = MealType.LUNCH,
  val extraHint: String = "",
  val aiConfig: AiConfig = AiConfig(),
  val phase: ScanPhase = ScanPhase.Idle,
  val isSaving: Boolean = false,
  val saveError: String? = null,
) {
  val isAiConfigured: Boolean get() = aiConfig.isConfigured
}

@HiltViewModel
class ScanViewModel @Inject constructor(
  private val savedStateHandle: SavedStateHandle,
  private val configStore: AiConfigStore,
  private val aiClient: AiVisionClient,
  private val imageCompressor: ImageCompressor,
  private val diaryRepository: DiaryRepository,
) : ViewModel() {

  private companion object {
    const val KEY_PENDING_RESULT = "pending_scan_result_v1"
    const val KEY_SELECTED_MEAL = "selected_meal_v1"
  }

  private val savedJson = Json { ignoreUnknownKeys = true }

  private val initialMealName: String? = savedStateHandle.get<String>(KEY_SELECTED_MEAL)
    ?: savedStateHandle["meal"]
  private val initialEpochDay: Long = savedStateHandle["epochDay"] ?: LocalDate.now().toEpochDay()

  private val restoredResult: ScanPhase.Result? = savedStateHandle.get<String>(KEY_PENDING_RESULT)
    ?.let { raw -> runCatching { savedJson.decodeFromString<SavedScanResult>(raw) }.getOrNull() }
    ?.let { saved ->
      ScanPhase.Result(
        photoPath = saved.photoPath,
        items = saved.items,
        aiNote = saved.aiNote,
        elapsedMs = saved.elapsedMs,
      )
    }

  private val _uiState = MutableStateFlow(
    ScanUiState(
      epochDay = initialEpochDay,
      selectedMeal = runCatching { MealType.valueOf(initialMealName ?: "") }
        .getOrDefault(defaultMealForCurrentHour()),
      phase = restoredResult ?: ScanPhase.Idle,
    ),
  )
  val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

  private var lastCompressedBytes: ByteArray? = null
  private var lastSavedPhotoPath: String? = restoredResult?.photoPath?.takeIf { it.isNotBlank() }
  private var analyzeJob: Job? = null

  init {
    viewModelScope.launch {
      configStore.configFlow.collect { cfg ->
        _uiState.update { it.copy(aiConfig = cfg) }
      }
    }
  }

  fun createTempCameraUri(): Uri = imageCompressor.createTempCameraUri()

  fun selectMeal(meal: MealType) {
    savedStateHandle[KEY_SELECTED_MEAL] = meal.name
    _uiState.update { it.copy(selectedMeal = meal, saveError = null) }
  }

  fun updateExtraHint(hint: String) {
    _uiState.update { it.copy(extraHint = hint) }
  }

  private fun currentUnsavedPhotoPath(): String? = when (val p = _uiState.value.phase) {
    is ScanPhase.Analyzing -> p.photoPath
    is ScanPhase.Result -> p.photoPath
    is ScanPhase.Error -> p.photoPath
    else -> null
  }?.takeIf { it.isNotBlank() } ?: lastSavedPhotoPath

  fun onImagePicked(uri: Uri) {
    analyzeJob?.cancel()
    val stalePhoto = currentUnsavedPhotoPath()
    lastCompressedBytes = null
    lastSavedPhotoPath = null
    clearPersistedResult()
    imageCompressor.deletePhotoIfOwned(stalePhoto)

    analyzeJob = viewModelScope.launch {
      val cfg = configStore.getCurrent()
      if (!cfg.isConfigured) {
        _uiState.update {
          it.copy(
            saveError = null,
            phase = ScanPhase.Error(
              photoPath = null,
              message = "请先配置大模型 API（Base URL、API Key 与视觉模型名）后再进行拍照识别",
              detail = null,
            ),
          )
        }
        return@launch
      }

      val prepared = runCatching { imageCompressor.compressAndSave(uri) }.getOrElse { err ->
        _uiState.update {
          it.copy(
            saveError = null,
            phase = ScanPhase.Error(
              photoPath = null,
              message = err.message ?: "读取或压缩图片失败，请换一张图片重试",
              detail = null,
            ),
          )
        }
        return@launch
      }

      lastCompressedBytes = prepared.jpegBytes
      lastSavedPhotoPath = prepared.savedFilePath
      runAnalysis(cfg, prepared.jpegBytes, prepared.savedFilePath)
    }
  }

  fun retryAnalysis() {
    val bytes = lastCompressedBytes
    val path = lastSavedPhotoPath
    if (bytes == null || path == null) {
      resetToIdle()
      return
    }
    analyzeJob?.cancel()
    analyzeJob = viewModelScope.launch {
      val cfg = configStore.getCurrent()
      runAnalysis(cfg, bytes, path)
    }
  }

  fun cancelAnalysis() {
    analyzeJob?.cancel()
    resetToIdle()
  }

  fun resetToIdle() {
    val stalePhoto = currentUnsavedPhotoPath()
    lastCompressedBytes = null
    lastSavedPhotoPath = null
    clearPersistedResult()
    imageCompressor.deletePhotoIfOwned(stalePhoto)
    _uiState.update { it.copy(phase = ScanPhase.Idle, saveError = null) }
  }

  private suspend fun runAnalysis(cfg: AiConfig, jpegBytes: ByteArray, photoPath: String) {
    _uiState.update {
      it.copy(phase = ScanPhase.Analyzing(photoPath = photoPath, modelName = cfg.model))
    }

    val stateSnapshot = _uiState.value
    val result = aiClient.analyze(
      config = cfg,
      jpegBytes = jpegBytes,
      meal = stateSnapshot.selectedMeal,
      extraUserHint = stateSnapshot.extraHint,
    )

    result.fold(
      onSuccess = { outcome ->
        val next = ScanPhase.Result(
          photoPath = photoPath,
          items = outcome.analysis.foods,
          aiNote = outcome.analysis.note,
          elapsedMs = outcome.elapsedMs,
        )
        _uiState.update { it.copy(phase = next) }
        persistResult(next)
      },
      onFailure = { err ->
        if (err is CancellationException) throw err
        val aiErr = err as? AiException
        _uiState.update {
          it.copy(
            phase = ScanPhase.Error(
              photoPath = photoPath,
              message = aiErr?.userMessage ?: (err.message ?: "AI 识别失败，请重试"),
              detail = aiErr?.detail,
            ),
          )
        }
      },
    )
  }

  fun updateItemGrams(localId: String, newGrams: Double) {
    updateResult { res ->
      val updated = res.items.map { item ->
        if (item.localId == localId) {
          val scaled = NutritionCalculator.scaleByGrams(
            oldGrams = item.grams,
            newGrams = newGrams,
            kcal = item.kcal,
            protein = item.protein,
            fat = item.fat,
            carbs = item.carbs,
          )
          item.copy(
            grams = scaled.grams,
            kcal = scaled.kcal,
            protein = scaled.protein,
            fat = scaled.fat,
            carbs = scaled.carbs,
          )
        } else {
          item
        }
      }
      res.copy(items = updated)
    }
  }

  fun updateItemFull(localId: String, draft: FoodDraft) {
    updateResult { res ->
      val updated = res.items.map { item ->
        if (item.localId == localId) {
          item.copy(
            name = draft.name,
            grams = draft.grams,
            kcal = draft.kcal,
            protein = draft.protein,
            fat = draft.fat,
            carbs = draft.carbs,
          )
        } else {
          item
        }
      }
      res.copy(items = updated)
    }
  }

  fun removeItem(localId: String) {
    updateResult { res ->
      res.copy(items = res.items.filterNot { it.localId == localId })
    }
  }

  fun addManualItem(draft: FoodDraft) {
    var nextResult: ScanPhase.Result? = null
    var discardedPhoto: String? = null
    _uiState.update { state ->
      val newFood = AnalyzedFood(
        name = draft.name,
        grams = draft.grams,
        kcal = draft.kcal,
        protein = draft.protein,
        fat = draft.fat,
        carbs = draft.carbs,
        confidence = 1.0,
      )
      val next = when (val phase = state.phase) {
        is ScanPhase.Result -> {
          if (phase.items.isEmpty()) {
            discardedPhoto = phase.photoPath
            phase.copy(
              photoPath = "",
              items = listOf(newFood),
              aiNote = "",
              elapsedMs = 0L,
            )
          } else {
            phase.copy(items = phase.items + newFood)
          }
        }
        else -> {
          discardedPhoto = currentUnsavedPhotoPath()
          ScanPhase.Result(
            photoPath = "",
            items = listOf(newFood),
            aiNote = "",
            elapsedMs = 0L,
          )
        }
      }
      nextResult = next
      state.copy(phase = next, saveError = null)
    }
    if (!discardedPhoto.isNullOrBlank()) {
      lastCompressedBytes = null
      lastSavedPhotoPath = null
      imageCompressor.deletePhotoIfOwned(discardedPhoto)
    }
    nextResult?.let(::persistResult)
  }

  /**
   * Saves the entire meal recognition result as ONE unified FoodEntry row,
   * preserving every individual dish inside `subItemsJson` for later inspection or editing.
   */
  fun saveAllToDiary() {
    val state = _uiState.value
    if (state.isSaving) return
    val res = state.phase as? ScanPhase.Result ?: return
    if (res.items.isEmpty()) return

    _uiState.update { it.copy(isSaving = true, saveError = null) }
    viewModelScope.launch {
      try {
        val subItems = res.items.map { item ->
          MealSubItem(
            id = item.localId,
            name = item.name,
            grams = item.grams,
            kcal = item.kcal,
            protein = item.protein,
            fat = item.fat,
            carbs = item.carbs,
          )
        }
        val unifiedEntry = FoodEntry(
          epochDay = state.epochDay,
          meal = state.selectedMeal,
          name = MealSubItemsCodec.buildMealTitle(subItems),
          grams = subItems.sumOf { it.grams },
          kcal = subItems.sumOf { it.kcal },
          protein = subItems.sumOf { it.protein },
          fat = subItems.sumOf { it.fat },
          carbs = subItems.sumOf { it.carbs },
          photoPath = res.photoPath.takeIf { it.isNotBlank() },
          source = if (res.elapsedMs > 0) FoodSource.AI else FoodSource.MANUAL,
          createdAt = System.currentTimeMillis(),
          subItemsJson = MealSubItemsCodec.encode(subItems),
          aiNote = res.aiNote,
        )
        diaryRepository.addFood(unifiedEntry)
        lastCompressedBytes = null
        lastSavedPhotoPath = null
        clearPersistedResult()
        _uiState.update { it.copy(isSaving = false, saveError = null, phase = ScanPhase.Saved) }
      } catch (e: CancellationException) {
        _uiState.update { it.copy(isSaving = false) }
        throw e
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            isSaving = false,
            phase = res,
            saveError = "保存记录失败：${e.message ?: "请重试"}",
          )
        }
      }
    }
  }

  private inline fun updateResult(transform: (ScanPhase.Result) -> ScanPhase.Result) {
    var nextResult: ScanPhase.Result? = null
    _uiState.update { state ->
      val current = state.phase as? ScanPhase.Result ?: return@update state
      val next = transform(current)
      nextResult = next
      state.copy(phase = next, saveError = null)
    }
    nextResult?.let(::persistResult)
  }

  private fun persistResult(result: ScanPhase.Result) {
    savedStateHandle[KEY_PENDING_RESULT] = savedJson.encodeToString(
      SavedScanResult(
        photoPath = result.photoPath,
        items = result.items,
        aiNote = result.aiNote,
        elapsedMs = result.elapsedMs,
      ),
    )
  }

  private fun clearPersistedResult() {
    savedStateHandle.remove<String>(KEY_PENDING_RESULT)
  }

  private fun defaultMealForCurrentHour(): MealType {
    val hour = java.time.LocalTime.now().hour
    return when {
      hour < 10 -> MealType.BREAKFAST
      hour < 15 -> MealType.LUNCH
      hour < 21 -> MealType.DINNER
      else -> MealType.SNACK
    }
  }
}
