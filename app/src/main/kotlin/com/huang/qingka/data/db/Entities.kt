package com.huang.qingka.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.huang.qingka.domain.FoodSource
import com.huang.qingka.domain.MealType
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class MealSubItem(
  val id: String = UUID.randomUUID().toString(),
  val name: String,
  val grams: Double,
  val kcal: Double,
  val protein: Double,
  val fat: Double,
  val carbs: Double,
)

object MealSubItemsCodec {
  private val json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
  }

  fun encode(items: List<MealSubItem>): String {
    if (items.isEmpty()) return ""
    return runCatching { json.encodeToString(items) }.getOrDefault("")
  }

  fun decode(raw: String): List<MealSubItem> {
    if (raw.isBlank()) return emptyList()
    return runCatching { json.decodeFromString<List<MealSubItem>>(raw) }.getOrDefault(emptyList())
  }

  fun buildMealTitle(items: List<MealSubItem>): String = when {
    items.isEmpty() -> "餐食记录"
    items.size == 1 -> items[0].name
    items.size <= 3 -> items.joinToString("、") { it.name }
    else -> "${items.take(3).joinToString("、") { it.name }}等${items.size}样"
  }
}

@Entity(
  tableName = "food_entries",
  indices = [Index("epochDay")],
)
data class FoodEntry(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val epochDay: Long,
  val meal: MealType,
  val name: String,
  val grams: Double,
  val kcal: Double,
  val protein: Double,
  val fat: Double,
  val carbs: Double,
  val photoPath: String? = null,
  val source: FoodSource = FoodSource.MANUAL,
  val createdAt: Long = System.currentTimeMillis(),
  val subItemsJson: String = "",
  val aiNote: String = "",
) {
  fun decodedSubItems(): List<MealSubItem> = MealSubItemsCodec.decode(subItemsJson)
}

@Entity(
  tableName = "weight_entries",
  indices = [Index("epochDay")],
)
data class WeightEntry(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val epochDay: Long,
  val kg: Double,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
  tableName = "exercise_entries",
  indices = [Index("epochDay")],
)
data class ExerciseEntry(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val epochDay: Long,
  val name: String,
  val kcal: Double,
  val createdAt: Long = System.currentTimeMillis(),
)
