package com.huang.qingka.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.aiConfigDataStore by preferencesDataStore(name = "ai_config")

@Serializable
data class AiConfig(
  val presetId: String = "qwen",
  val baseUrl: String = "https://dashscope.aliyuncs.com/compatible-mode/v1",
  val apiKey: String = "",
  val model: String = "qwen-vl-max",
  val temperature: Double = 0.2,
  val jsonMode: Boolean = false,
  val timeoutSec: Int = 60,
  val customPrompt: String = "",
) {
  val isConfigured: Boolean
    get() = baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank()
}

@Singleton
class AiConfigStore @Inject constructor(
  @param:ApplicationContext private val context: Context,
  private val cipher: KeyCipher,
) {
  private object Keys {
    val PRESET_ID = stringPreferencesKey("preset_id")
    val BASE_URL = stringPreferencesKey("base_url")
    val API_KEY_ENC = stringPreferencesKey("api_key_encrypted")
    val MODEL = stringPreferencesKey("model")
    val TEMPERATURE = doublePreferencesKey("temperature")
    val JSON_MODE = booleanPreferencesKey("json_mode")
    val TIMEOUT_SEC = intPreferencesKey("timeout_sec")
    val CUSTOM_PROMPT = stringPreferencesKey("custom_prompt")
  }

  val configFlow: Flow<AiConfig> = context.aiConfigDataStore.data.map { prefs ->
    val encKey = prefs[Keys.API_KEY_ENC].orEmpty()
    AiConfig(
      presetId = prefs[Keys.PRESET_ID] ?: "qwen",
      baseUrl = prefs[Keys.BASE_URL] ?: "https://dashscope.aliyuncs.com/compatible-mode/v1",
      apiKey = if (encKey.isNotEmpty()) cipher.decrypt(encKey) else "",
      model = prefs[Keys.MODEL] ?: "qwen-vl-max",
      temperature = prefs[Keys.TEMPERATURE] ?: 0.2,
      jsonMode = prefs[Keys.JSON_MODE] ?: false,
      timeoutSec = prefs[Keys.TIMEOUT_SEC] ?: 60,
      customPrompt = prefs[Keys.CUSTOM_PROMPT] ?: "",
    )
  }

  suspend fun getCurrent(): AiConfig = configFlow.first()

  suspend fun save(config: AiConfig) {
    val encrypted = if (config.apiKey.isNotBlank()) cipher.encrypt(config.apiKey.trim()) else ""
    context.aiConfigDataStore.edit { prefs ->
      prefs[Keys.PRESET_ID] = config.presetId
      prefs[Keys.BASE_URL] = config.baseUrl.trim()
      prefs[Keys.API_KEY_ENC] = encrypted
      prefs[Keys.MODEL] = config.model.trim()
      prefs[Keys.TEMPERATURE] = config.temperature.coerceIn(0.0, 1.5)
      prefs[Keys.JSON_MODE] = config.jsonMode
      prefs[Keys.TIMEOUT_SEC] = config.timeoutSec.coerceIn(10, 180)
      prefs[Keys.CUSTOM_PROMPT] = config.customPrompt.trim()
    }
  }
}
