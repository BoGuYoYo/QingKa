package com.huang.qingka.data.ai

class AiException(
  val userMessage: String,
  val detail: String? = null,
  val httpCode: Int? = null,
) : Exception(userMessage)

object Endpoint {
  /**
   * Normalizes user-provided OpenAI-compatible base URLs into a chat completions endpoint.
   * Accepts `.../v1`, `.../v1/`, or full `.../chat/completions`.
   */
  fun chatCompletions(baseUrl: String): String {
    val trimmed = baseUrl.trim().trimEnd('/')
    if (trimmed.isEmpty()) {
      throw AiException("请先填写 Base URL 接口地址")
    }
    if (!trimmed.startsWith("http://", ignoreCase = true) &&
      !trimmed.startsWith("https://", ignoreCase = true)
    ) {
      throw AiException("接口地址需以 http:// 或 https:// 开头")
    }
    return if (trimmed.endsWith("/chat/completions", ignoreCase = true)) {
      trimmed
    } else {
      "$trimmed/chat/completions"
    }
  }
}
