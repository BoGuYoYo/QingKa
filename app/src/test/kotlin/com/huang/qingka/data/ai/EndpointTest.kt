package com.huang.qingka.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EndpointTest {

  @Test
  fun normalizesVariousBaseUrlFormats() {
    assertEquals(
      "https://api.openai.com/v1/chat/completions",
      Endpoint.chatCompletions("https://api.openai.com/v1"),
    )
    assertEquals(
      "https://api.openai.com/v1/chat/completions",
      Endpoint.chatCompletions("  https://api.openai.com/v1/  "),
    )
    assertEquals(
      "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions",
      Endpoint.chatCompletions("https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions"),
    )
    assertEquals(
      "https://example.com/api/v3/chat/completions",
      Endpoint.chatCompletions("https://example.com/api/v3/chat/completions/"),
    )
    assertEquals(
      "http://192.168.1.20:8000/v1/chat/completions",
      Endpoint.chatCompletions("http://192.168.1.20:8000/v1"),
    )
  }

  @Test
  fun rejectsMissingSchemeOrBlankUrl() {
    assertThrows(AiException::class.java) { Endpoint.chatCompletions("") }
    assertThrows(AiException::class.java) { Endpoint.chatCompletions("api.openai.com/v1") }
  }
}
