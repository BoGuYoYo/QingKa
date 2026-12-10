package com.huang.qingka.data.ai

import com.huang.qingka.data.prefs.AiConfig
import com.huang.qingka.domain.MealType
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response

data class AiAnalysisOutcome(
  val analysis: FoodAnalysis,
  val elapsedMs: Long,
)

class AiVisionClient(
  private val baseClient: OkHttpClient,
  private val json: Json,
) {

  suspend fun analyze(
    config: AiConfig,
    jpegBytes: ByteArray,
    meal: MealType,
    extraUserHint: String = "",
  ): Result<AiAnalysisOutcome> = withContext(Dispatchers.IO) {
    runCatching {
      if (config.apiKey.isBlank()) {
        throw AiException("请先在 AI 设置中填写 API Key")
      }
      if (config.model.isBlank()) {
        throw AiException("请先填写模型名称（如 qwen-vl-max、gpt-4o-mini）")
      }

      val url = Endpoint.chatCompletions(config.baseUrl)
      val effectivePrompt = config.customPrompt.trim().ifBlank { Prompts.DEFAULT_SYSTEM_PROMPT }
      val userText = buildString {
        appendLine("【识别任务与输出规范（必须严格遵守）】")
        appendLine(effectivePrompt)
        appendLine()
        append("【本次餐食】这是我的${meal.label}，请根据图片识别食物并严格按上述 JSON 格式直接输出结果，不要输出任何非 JSON 说明文字。")
        if (extraUserHint.isNotBlank()) {
          append("\n【用户补充说明】")
          append(extraUserHint.trim())
        }
      }
      val base64Image = Base64.getEncoder().encodeToString(jpegBytes)

      val payload = buildJsonObject {
        put("model", config.model.trim())
        put("temperature", config.temperature)
        if (config.jsonMode) {
          putJsonObject("response_format") { put("type", "json_object") }
        }
        putJsonArray("messages") {
          addJsonObject {
            put("role", "system")
            put("content", effectivePrompt)
          }
          addJsonObject {
            put("role", "user")
            putJsonArray("content") {
              addJsonObject {
                put("type", "text")
                put("text", userText)
              }
              addJsonObject {
                put("type", "image_url")
                putJsonObject("image_url") {
                  put("url", "data:image/jpeg;base64,$base64Image")
                }
              }
            }
          }
        }
      }

      val request = Request.Builder()
        .url(url)
        .header("Authorization", "Bearer ${config.apiKey.trim()}")
        .header("Content-Type", "application/json")
        .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
        .build()

      val timeout = config.timeoutSec.coerceIn(10, 180).toLong()
      val client = baseClient.newBuilder()
        .connectTimeout(timeout, TimeUnit.SECONDS)
        .readTimeout(timeout, TimeUnit.SECONDS)
        .writeTimeout(timeout, TimeUnit.SECONDS)
        .build()

      val startMs = System.currentTimeMillis()
      val rawBody = try {
        client.awaitResponse(request).use { response ->
          val bodyStr = response.body?.string().orEmpty()
          if (!response.isSuccessful) {
            throw mapHttpError(response.code, bodyStr)
          }
          bodyStr
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: AiException) {
        throw e
      } catch (e: SocketTimeoutException) {
        throw AiException("请求超时（${config.timeoutSec}秒），可在高级选项调大超时后重试", detail = e.message)
      } catch (e: UnknownHostException) {
        throw AiException("无法解析服务器地址，请检查网络或 Base URL", detail = e.message)
      } catch (e: ConnectException) {
        throw AiException("无法连接到接口服务器，请检查网络或代理设置", detail = e.message)
      } catch (e: IOException) {
        throw AiException("网络请求异常：${e.message ?: "请稍后重试"}", detail = e.message)
      }

      val contentText = extractAssistantContent(rawBody)
      val analysis = FoodJsonParser.parse(contentText)
      AiAnalysisOutcome(
        analysis = analysis,
        elapsedMs = System.currentTimeMillis() - startMs,
      )
    }.onFailure { err ->
      if (err is CancellationException) throw err
    }
  }

  private suspend fun OkHttpClient.awaitResponse(request: Request): Response =
    suspendCancellableCoroutine { cont ->
      val call = newCall(request)
      cont.invokeOnCancellation { call.cancel() }
      call.enqueue(
        object : Callback {
          override fun onFailure(call: Call, e: IOException) {
            if (cont.isActive) {
              cont.resumeWithException(e)
            }
          }

          override fun onResponse(call: Call, response: Response) {
            if (cont.isActive) {
              cont.resume(response) { _, res, _ -> res.close() }
            } else {
              response.close()
            }
          }
        },
      )
    }

  private fun extractAssistantContent(responseBody: String): String {
    val root = runCatching { json.parseToJsonElement(responseBody).jsonObject }
      .getOrElse { throw AiException("接口返回了非 JSON 内容，请检查 Base URL 是否正确", detail = responseBody.take(300)) }

    val choices = root["choices"]?.jsonArray
    if (choices.isNullOrEmpty()) {
      val errMsg = extractErrorMessage(root)
      throw AiException(errMsg ?: "模型未返回有效结果（choices 为空）", detail = responseBody.take(300))
    }

    val message = choices[0].jsonObject["message"]?.jsonObject
      ?: throw AiException("响应结构异常：缺少 message 字段", detail = responseBody.take(300))

    val contentElem = message["content"]
      ?: throw AiException("模型返回内容为空，请重试", detail = responseBody.take(300))

    return when (contentElem) {
      is JsonPrimitive -> contentElem.contentOrNull.orEmpty()
      is JsonArray -> contentElem.mapNotNull { part ->
        (part as? JsonObject)?.get("text")?.let { (it as? JsonPrimitive)?.contentOrNull }
      }.joinToString("\n")
      else -> contentElem.toString()
    }
  }

  private fun mapHttpError(code: Int, body: String): AiException {
    val serverMsg = runCatching {
      extractErrorMessage(json.parseToJsonElement(body).jsonObject)
    }.getOrNull()
    val lower = (serverMsg ?: body).lowercase()

    val looksLikeNoVision = lower.contains("image") ||
      lower.contains("vision") ||
      lower.contains("multimodal") ||
      lower.contains("content must be a string") ||
      lower.contains("does not support image")

    val userMsg = when {
      code == 401 -> "API Key 无效或已过期（401），请检查密钥是否正确"
      code == 403 -> "无权限访问该模型或账户受限（403）"
      code == 404 -> "接口地址或模型名称不存在（404），请核对 Base URL 和模型名"
      code == 429 -> "请求过于频繁或余额/配额不足（429），请稍后再试"
      code == 400 && looksLikeNoVision -> "当前模型不支持图片输入，请切换支持视觉的模型（如 qwen-vl-max、doubao-vision、gpt-4o-mini）"
      code == 400 && lower.contains("response_format") -> "该模型不支持 JSON 模式，请在高级选项中关闭「强制 JSON 模式」"
      code in 500..599 -> "大模型服务暂时繁忙（HTTP $code），请稍后重试"
      !serverMsg.isNullOrBlank() -> "接口返回错误（HTTP $code）：$serverMsg"
      else -> "请求失败（HTTP $code），请检查配置后重试"
    }
    return AiException(userMessage = userMsg, detail = serverMsg ?: body.take(300), httpCode = code)
  }

  private fun extractErrorMessage(root: JsonObject): String? {
    val err = root["error"]
    return when (err) {
      is JsonObject -> (err["message"] as? JsonPrimitive)?.contentOrNull
      is JsonPrimitive -> err.contentOrNull
      else -> (root["message"] as? JsonPrimitive)?.contentOrNull
    }
  }
}
