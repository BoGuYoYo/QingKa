package com.huang.qingka.data.ai

import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Serializable
data class AnalyzedFood(
  val localId: String = UUID.randomUUID().toString(),
  val name: String,
  val grams: Double,
  val kcal: Double,
  val protein: Double,
  val fat: Double,
  val carbs: Double,
  val confidence: Double = 0.8,
)

data class FoodAnalysis(
  val foods: List<AnalyzedFood>,
  val note: String = "",
)

object FoodJsonParser {

  private val tolerantJson = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  private val numberRegex = Regex("""-?\d+(?:\.\d+)?""")
  private val thinkTagRegex = Regex("""<think>[\s\S]*?</think>""", RegexOption.IGNORE_CASE)

  fun parse(rawText: String): FoodAnalysis {
    val cleaned = rawText
      .replace(thinkTagRegex, "")
      .trim()

    val jsonBlock = extractFirstJsonObject(cleaned)
      ?: throw AiException("AI 未返回有效的 JSON 结果，请重试或检查模型配置", detail = rawText.take(300))

    val root = runCatching { tolerantJson.parseToJsonElement(jsonBlock) as? JsonObject }
      .getOrNull()
      ?: throw AiException("AI 返回的数据格式解析失败，请重试", detail = jsonBlock.take(300))

    val foodsElement = root["foods"] ?: root["items"]
    val foodsArray = foodsElement as? JsonArray
      ?: throw AiException("AI 返回结果缺少 foods 食物列表字段", detail = jsonBlock.take(300))

    val foods = foodsArray.mapNotNull { elem ->
      val obj = elem as? JsonObject ?: return@mapNotNull null
      val name = obj.stringField("name", "food", "title")?.trim().orEmpty()
      if (name.isEmpty()) return@mapNotNull null

      val grams = obj.numberField("grams", "gram", "weight", "portion_g").coerceAtLeast(1.0)
      val kcal = obj.numberField("kcal", "calories", "calorie", "energy_kcal").coerceAtLeast(0.0)
      val protein = obj.numberField("protein", "protein_g").coerceAtLeast(0.0)
      val fat = obj.numberField("fat", "fat_g").coerceAtLeast(0.0)
      val carbs = obj.numberField("carbs", "carb", "carbohydrate", "carbohydrates", "carbs_g").coerceAtLeast(0.0)
      val confidence = obj.numberField("confidence", default = 0.8).coerceIn(0.0, 1.0)

      AnalyzedFood(
        name = name,
        grams = grams,
        kcal = kcal,
        protein = protein,
        fat = fat,
        carbs = carbs,
        confidence = confidence,
      )
    }

    val note = root.stringField("note", "advice", "summary")?.trim().orEmpty()
    return FoodAnalysis(foods = foods, note = note)
  }

  /**
   * Extracts the first balanced `{ ... }` JSON object from arbitrary text (including markdown fences).
   */
  internal fun extractFirstJsonObject(text: String): String? {
    var start = -1
    var depth = 0
    var inString = false
    var escaped = false

    for (i in text.indices) {
      val ch = text[i]
      if (escaped) {
        escaped = false
        continue
      }
      if (ch == '\\' && inString) {
        escaped = true
        continue
      }
      if (ch == '"') {
        inString = !inString
        continue
      }
      if (!inString) {
        if (ch == '{') {
          if (depth == 0) start = i
          depth++
        } else if (ch == '}') {
          if (depth > 0) {
            depth--
            if (depth == 0 && start >= 0) {
              return text.substring(start, i + 1)
            }
          }
        }
      }
    }
    return null
  }

  private fun JsonObject.stringField(vararg keys: String): String? {
    for (k in keys) {
      val prim = this[k] as? JsonPrimitive ?: continue
      val str = prim.contentOrNull
      if (!str.isNullOrBlank()) return str
    }
    return null
  }

  private fun JsonObject.numberField(vararg keys: String, default: Double = 0.0): Double {
    for (k in keys) {
      val value = this[k] ?: continue
      val parsed = parseNumber(value)
      if (parsed != null) return parsed
    }
    return default
  }

  private fun parseNumber(element: JsonElement): Double? {
    val prim = element as? JsonPrimitive ?: return null
    val raw = prim.contentOrNull?.trim() ?: return null
    raw.toDoubleOrNull()?.let { return it }
    return numberRegex.find(raw)?.value?.toDoubleOrNull()
  }
}
