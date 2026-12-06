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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface ConnectionTestState {
  data object Idle : ConnectionTestState
  data object Running : ConnectionTestState
  data class Success(val elapsedMs: Long, val summary: String) : ConnectionTestState
  data class Failure(val message: String, val detail: String? = null) : ConnectionTestState
}

data class AiSettingsUiState(
  val config: AiConfig = AiConfig(),
  val showApiKey: Boolean = false,
  val showAdvanced: Boolean = false,
  val testState: ConnectionTestState = ConnectionTestState.Idle,
  val savedNotice: String? = null,
)

@HiltViewModel
class AiSettingsViewModel @Inject constructor(
  private val configStore: AiConfigStore,
  private val aiClient: AiVisionClient,
  private val imageCompressor: ImageCompressor,
) : ViewModel() {

  private val _uiState = MutableStateFlow(AiSettingsUiState())
  val uiState: StateFlow<AiSettingsUiState> = _uiState.asStateFlow()

  init {
    viewModelScope.launch {
      val initial = configStore.configFlow.first()
      _uiState.update { it.copy(config = initial) }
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
      state.copy(config = updated, testState = ConnectionTestState.Idle, savedNotice = null)
    }
  }

  fun updateBaseUrl(value: String) {
    _uiState.update { it.copy(config = it.config.copy(baseUrl = value), savedNotice = null) }
  }

  fun updateApiKey(value: String) {
    _uiState.update { it.copy(config = it.config.copy(apiKey = value), savedNotice = null) }
  }

  fun updateModel(value: String) {
    _uiState.update { it.copy(config = it.config.copy(model = value), savedNotice = null) }
  }

  fun updateTemperature(value: Double) {
    val rounded = (value * 10.0).roundToInt() / 10.0
    _uiState.update { it.copy(config = it.config.copy(temperature = rounded), savedNotice = null) }
  }

  fun updateJsonMode(enabled: Boolean) {
    _uiState.update { it.copy(config = it.config.copy(jsonMode = enabled), savedNotice = null) }
  }

  fun updateTimeout(seconds: Int) {
    _uiState.update {
      it.copy(config = it.config.copy(timeoutSec = seconds.coerceIn(10, 180)), savedNotice = null)
    }
  }

  fun updateCustomPrompt(value: String) {
    _uiState.update { it.copy(config = it.config.copy(customPrompt = value), savedNotice = null) }
  }

  fun resetDefaultPrompt() {
    _uiState.update { it.copy(config = it.config.copy(customPrompt = ""), savedNotice = null) }
  }

  fun toggleShowApiKey() {
    _uiState.update { it.copy(showApiKey = !it.showApiKey) }
  }

  fun toggleShowAdvanced() {
    _uiState.update { it.copy(showAdvanced = !it.showAdvanced) }
  }

  fun save(onSaved: () -> Unit = {}) {
    viewModelScope.launch {
      configStore.save(_uiState.value.config)
      _uiState.update { it.copy(savedNotice = "配置已加密保存") }
      onSaved()
    }
  }

  fun testConnection() {
    val cfg = _uiState.value.config
    viewModelScope.launch {
      _uiState.update { it.copy(testState = ConnectionTestState.Running, savedNotice = null) }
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
          // Auto-save valid config on successful test
          configStore.save(cfg)
          _uiState.update {
            it.copy(
              testState = ConnectionTestState.Success(outcome.elapsedMs, itemsText),
              savedNotice = "测试通过并已自动保存",
            )
          }
        },
        onFailure = { err ->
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
