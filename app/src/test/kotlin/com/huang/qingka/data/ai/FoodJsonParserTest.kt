package com.huang.qingka.data.ai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodJsonParserTest {

  @Test
  fun parsesCleanJson() {
    val raw = """
      {"foods":[{"name":"白米饭","grams":150,"kcal":174,"protein":3.9,"fat":0.5,"carbs":38.9,"confidence":0.92}],
       "note":"建议搭配适量蔬菜和优质蛋白"}
    """.trimIndent()
    val result = FoodJsonParser.parse(raw)
    assertEquals(1, result.foods.size)
    assertEquals("白米饭", result.foods[0].name)
    assertEquals(150.0, result.foods[0].grams, 0.01)
    assertEquals(174.0, result.foods[0].kcal, 0.01)
    assertEquals("建议搭配适量蔬菜和优质蛋白", result.note)
  }

  @Test
  fun parsesMarkdownFencedAndChatterWrappedJson() {
    val raw = """
      <think>先看看图片里有什么食物……有鸡蛋和牛奶</think>
      好的，这是您的餐食识别结果：
      ```json
      {
        "foods": [
          {"name": "水煮蛋", "grams": "50g", "kcal": "72 kcal", "protein": "6.3克", "fat": 4.8},
          {"name": "纯牛奶", "grams": 250, "kcal": 135, "carbs": 12.0}
        ],
        "note": "优质蛋白早餐"
      }
      ```
      希望对您有帮助！
    """.trimIndent()

    val result = FoodJsonParser.parse(raw)
    assertEquals(2, result.foods.size)
    assertEquals("水煮蛋", result.foods[0].name)
    assertEquals(50.0, result.foods[0].grams, 0.01)
    assertEquals(72.0, result.foods[0].kcal, 0.01)
    assertEquals(6.3, result.foods[0].protein, 0.01)
    assertEquals(0.0, result.foods[0].carbs, 0.01)
    assertEquals(250.0, result.foods[1].grams, 0.01)
  }

  @Test
  fun parsesEmptyFoodsArray() {
    val raw = """{"foods":[],"note":"图片中未检测到食物"}"""
    val result = FoodJsonParser.parse(raw)
    assertTrue(result.foods.isEmpty())
    assertEquals("图片中未检测到食物", result.note)
  }

  @Test
  fun throwsReadableExceptionOnInvalidJson() {
    val err = assertThrows(AiException::class.java) {
      FoodJsonParser.parse("不好意思，我无法识别这张图片。")
    }
    assertTrue(err.userMessage.isNotBlank())
  }
}
