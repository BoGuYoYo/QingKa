package com.huang.qingka.data.db

import com.huang.qingka.domain.MealType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MealSubItemsCodecTest {

  @Test
  fun encodesAndDecodesSubItemsRoundTrip() {
    val items = listOf(
      MealSubItem(id = "1", name = "米饭", grams = 150.0, kcal = 174.0, protein = 3.9, fat = 0.5, carbs = 38.9),
      MealSubItem(id = "2", name = "番茄炒蛋", grams = 200.0, kcal = 240.0, protein = 14.0, fat = 16.0, carbs = 9.5),
    )
    val encoded = MealSubItemsCodec.encode(items)
    val decoded = MealSubItemsCodec.decode(encoded)
    assertEquals(2, decoded.size)
    assertEquals("米饭", decoded[0].name)
    assertEquals(240.0, decoded[1].kcal, 0.01)
  }

  @Test
  fun buildsUnifiedMealTitlesCleanly() {
    val one = listOf(MealSubItem(name = "拿铁", grams = 300.0, kcal = 120.0, protein = 6.0, fat = 5.0, carbs = 12.0))
    assertEquals("拿铁", MealSubItemsCodec.buildMealTitle(one))

    val three = listOf(
      MealSubItem(name = "米饭", grams = 150.0, kcal = 174.0, protein = 3.9, fat = 0.5, carbs = 38.9),
      MealSubItem(name = "鸡胸肉", grams = 120.0, kcal = 160.0, protein = 31.0, fat = 3.0, carbs = 0.0),
      MealSubItem(name = "西兰花", grams = 100.0, kcal = 34.0, protein = 2.8, fat = 0.4, carbs = 6.6),
    )
    assertEquals("米饭、鸡胸肉、西兰花", MealSubItemsCodec.buildMealTitle(three))

    val four = three + MealSubItem(name = "紫菜汤", grams = 200.0, kcal = 25.0, protein = 2.0, fat = 0.5, carbs = 3.0)
    assertEquals("米饭、鸡胸肉、西兰花等4样", MealSubItemsCodec.buildMealTitle(four))
  }

  @Test
  fun mealTypesIncludeTreats() {
    assertTrue(MealType.entries.any { it == MealType.TREATS && it.label == "零食" })
  }
}
