package com.huang.qingka.ui.screens.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.huang.qingka.data.ai.AiException
import com.huang.qingka.data.ai.AiVisionClient
import com.huang.qingka.data.ai.Prompts
import com.huang.qingka.data.ai.ProviderPreset
import com.huang.qingka.data.prefs.AiConfig
import com.huang.qingka.data.prefs.AiConfigStore
import com.huang.qingka.data.util.ImageCompressor
import com.huang.qingka.domain.MealType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ConnectionTestState {
  data object Idle : ConnectionTestState
  data object Running : ConnectionTestState
  data class Success(val elapsedMs: Long, val summary: String) : ConnectionTestState
  data class Failure(val message: String, val detail: String? = null) : ConnectionTestState
}

data class AiSettingsUiState(
  val loaded: Boolean = false,
  val config: AiConfig = AiConfig(),
  val showApiKey: Boolean = false,
  val showAdvanced: Boolean = false,
  val testState: ConnectionTestState = ConnectionTestState.Idle,
  val savedNotice: String? = null,
  val saveError: String? = null,
)

@HiltViewModel
class AiSettingsViewModel @Inject constructor(
  private val configStore: AiConfigStore,
  private val aiClient: AiVisionClient,
  private val imageCompressor: ImageCompressor,
) : ViewModel() {

  private val _uiState = MutableStateFlow(AiSettingsUiState())
  val uiState: StateFlow<AiSettingsUiState> = _uiState.asStateFlow()

  private var testJob: Job? = null

  init {
    viewModelScope.launch {
      val initial = configStore.configFlow.first()
      _uiState.update { it.copy(loaded = true, config = initial) }
    }
  }

  fun selectPreset(preset: ProviderPreset) {
    _uiState.update { state ->
      val updated = if (preset.id == "custom") {
        state.config.copy(presetId = preset.id)
      } else {
        state.config.copy(
          presetId = preset.id,
          baseUrl = preset.baseUrl,
          model = preset.defaultModel,
        )
      }
      state.copy(
        config = updated,
        testState = ConnectionTestState.Idle,
        savedNotice = null,
        saveError = null,
      )
    }
  }

  fun updateBaseUrl(value: String) {
    _uiState.update { it.copy(config = it.config.copy(baseUrl = value), savedNotice = null, saveError = null) }
  }

  fun updateApiKey(value: String) {
    _uiState.update { it.copy(config = it.config.copy(apiKey = value), savedNotice = null, saveError = null) }
  }

  fun updateModel(value: String) {
    _uiState.update { it.copy(config = it.config.copy(model = value), savedNotice = null, saveError = null) }
  }

  fun updateTemperature(value: Double) {
    val rounded = (value * 10.0).roundToInt() / 10.0
    _uiState.update { it.copy(config = it.config.copy(temperature = rounded), savedNotice = null, saveError = null) }
  }

  fun updateJsonMode(enabled: Boolean) {
    _uiState.update { it.copy(config = it.config.copy(jsonMode = enabled), savedNotice = null, saveError = null) }
  }

  fun updateTimeout(seconds: Int) {
    _uiState.update {
      it.copy(config = it.config.copy(timeoutSec = seconds.coerceIn(10, 180)), savedNotice = null, saveError = null)
    }
  }

  fun updateCustomPrompt(value: String) {
    _uiState.update { it.copy(config = it.config.copy(customPrompt = value), savedNotice = null, saveError = null) }
  }

  fun resetDefaultPrompt() {
    _uiState.update { it.copy(config = it.config.copy(customPrompt = ""), savedNotice = null, saveError = null) }
  }

  fun toggleShowApiKey() {
    _uiState.update { it.copy(showApiKey = !it.showApiKey) }
  }

  fun toggleShowAdvanced() {
    _uiState.update { it.copy(showAdvanced = !it.showAdvanced) }
  }

  fun save(onSaved: () -> Unit = {}) {
    val cfgToSave = _uiState.value.config
    viewModelScope.launch {
      try {
        configStore.save(cfgToSave)
        _uiState.update { it.copy(savedNotice = "配置已加密保存", saveError = null) }
        onSaved()
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        _uiState.update {
          it.copy(
            savedNotice = null,
            saveError = "配置保存失败：${e.message ?: "API Key 加密异常"}",
          )
        }
      }
    }
  }

  fun testConnection() {
    val cfg = _uiState.value.config
    testJob?.cancel()
    testJob = viewModelScope.launch {
      _uiState.update {
        it.copy(
          testState = ConnectionTestState.Running,
          savedNotice = null,
          saveError = null,
        )
      }
      val sampleBytes = runCatching { imageCompressor.createSampleTestMealJpeg() }
        .getOrElse {
          _uiState.update { s ->
            s.copy(testState = ConnectionTestState.Failure("生成测试样图失败：${it.message}"))
          }
          return@launch
        }

      val result = aiClient.analyze(
        config = cfg,
        jpegBytes = sampleBytes,
        meal = MealType.LUNCH,
        extraUserHint = "这是一张用于连通性测试的示例餐食图。",
      )

      result.fold(
        onSuccess = { outcome ->
          val itemsText = if (outcome.analysis.foods.isEmpty()) {
            "接口正常响应（示例图未解析出菜品项）"
          } else {
            outcome.analysis.foods.joinToString("、") { "${it.name}(${it.kcal.roundToInt()}千卡)" }
          }
          val configUnchanged = _uiState.value.config == cfg
          var autoSaveError: String? = null
          if (configUnchanged) {
            try {
              configStore.save(cfg)
            } catch (e: CancellationException) {
              throw e
            } catch (e: Exception) {
              autoSaveError = "测试通过，但保存失败：${e.message ?: "API Key 加密异常"}"
            }
          }
          _uiState.update {
            it.copy(
              testState = ConnectionTestState.Success(outcome.elapsedMs, itemsText),
              savedNotice = when {
                autoSaveError != null -> null
                configUnchanged -> "测试通过并已自动保存"
                else -> "测试通过；你修改的新配置未被覆盖，请点击保存"
              },
              saveError = autoSaveError,
            )
          }
        },
        onFailure = { err ->
          if (err is CancellationException) throw err
          val aiErr = err as? AiException
          _uiState.update {
            it.copy(
              testState = ConnectionTestState.Failure(
                message = aiErr?.userMessage ?: (err.message ?: "连接失败"),
                detail = aiErr?.detail,
              ),
            )
          }
        },
      )
    }
  }

  fun defaultPromptPreview(): String = Prompts.DEFAULT_SYSTEM_PROMPT
}
