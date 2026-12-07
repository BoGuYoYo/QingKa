package com.huang.qingka.data.ai

import com.huang.qingka.data.prefs.AiConfig
import com.huang.qingka.domain.MealType
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AiVisionClientTest {

  private lateinit var server: MockWebServer
  private lateinit var client: AiVisionClient
  private val json = Json { ignoreUnknownKeys = true; isLenient = true }

  @Before
  fun setUp() {
    server = MockWebServer()
    server.start()
    client = AiVisionClient(OkHttpClient(), json)
  }

  @After
  fun tearDown() {
    server.shutdown()
  }

  @Test
  fun sendsValidOpenAiVisionRequestAndParsesResponse() = runTest {
    val assistantJson = """{"foods":[{"name":"番茄炒蛋","grams":200,"kcal":240,"protein":14.0,"fat":16.0,"carbs":9.5,"confidence":0.88}],"note":"营养均衡"}"""
    val mockResp = """{"choices":[{"message":{"content":${Json.encodeToString(assistantJson)}}}]}"""
    server.enqueue(MockResponse().setResponseCode(200).setBody(mockResp))

    val cfg = AiConfig(
      baseUrl = server.url("/v1").toString(),
      apiKey = "sk-test-secret",
      model = "qwen-vl-max",
      jsonMode = true,
    )
    val result = client.analyze(cfg, byteArrayOf(1, 2, 3, 4), MealType.LUNCH)
    assertTrue(result.isSuccess)
    val outcome = result.getOrThrow()
    assertEquals(1, outcome.analysis.foods.size)
    assertEquals("番茄炒蛋", outcome.analysis.foods[0].name)

    val recorded = server.takeRequest()
    assertEquals("/v1/chat/completions", recorded.path)
    assertEquals("Bearer sk-test-secret", recorded.getHeader("Authorization"))

    val reqBody = json.parseToJsonElement(recorded.body.readUtf8()).jsonObject
    assertEquals("qwen-vl-max", reqBody["model"]!!.jsonPrimitive.content)
    assertEquals("json_object", reqBody["response_format"]!!.jsonObject["type"]!!.jsonPrimitive.content)
    val userContent = reqBody["messages"]!!.jsonArray[1].jsonObject["content"]!!.jsonArray
    val imageUrl = userContent[1].jsonObject["image_url"]!!.jsonObject["url"]!!.jsonPrimitive.content
    assertTrue(imageUrl.startsWith("data:image/jpeg;base64,"))
  }

  @Test
  fun mapsHttp401And404AndNoVisionToFriendlyErrors() = runTest {
    server.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":{"message":"Invalid API key"}}"""))
    val baseCfg = AiConfig(baseUrl = server.url("/v1").toString(), apiKey = "bad", model = "m")

    val r401 = client.analyze(baseCfg, byteArrayOf(1, 2), MealType.BREAKFAST)
    assertTrue(r401.isFailure)
    val e401 = r401.exceptionOrNull() as AiException
    assertEquals(401, e401.httpCode)
    assertTrue(e401.userMessage.contains("API Key"))

    server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":{"message":"Model not found"}}"""))
    val r404 = client.analyze(baseCfg, byteArrayOf(1, 2), MealType.DINNER)
    assertTrue(r404.isFailure)
    assertTrue((r404.exceptionOrNull() as AiException).userMessage.contains("404"))

    server.enqueue(MockResponse().setResponseCode(400).setBody("""{"error":{"message":"This model does not support image input"}}"""))
    val rVision = client.analyze(baseCfg, byteArrayOf(1, 2), MealType.SNACK)
    assertTrue(rVision.isFailure)
    assertTrue((rVision.exceptionOrNull() as AiException).userMessage.contains("不支持图片"))
  }

  @Test
  fun cancelsUnderlyingHttpCallWhenCoroutineIsCancelled() = runBlocking {
    server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
    val cfg = AiConfig(
      baseUrl = server.url("/v1").toString(),
      apiKey = "sk-cancel-test",
      model = "qwen-vl-max",
      timeoutSec = 30,
    )

    val job = launch(Dispatchers.Default) {
      client.analyze(cfg, byteArrayOf(1, 2, 3), MealType.LUNCH)
    }

    // Wait until the server actually receives the HTTP request
    val recorded = server.takeRequest(5, TimeUnit.SECONDS)
    assertTrue(recorded != null)

    val cancelStart = System.currentTimeMillis()
    job.cancel()
    job.join()
    val elapsed = System.currentTimeMillis() - cancelStart

    assertTrue(job.isCancelled)
    assertTrue("Expected fast cancellation without waiting for socket timeout, took ${elapsed}ms", elapsed < 2_000L)
  }
}
