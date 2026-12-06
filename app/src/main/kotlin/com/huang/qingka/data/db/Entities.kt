package com.huang.qingka.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.huang.qingka.domain.FoodSource
import com.huang.qingka.domain.MealType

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
)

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
