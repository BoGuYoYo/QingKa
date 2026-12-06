package com.huang.qingka.data.db

import androidx.room.TypeConverter
import com.huang.qingka.domain.FoodSource
import com.huang.qingka.domain.MealType

class Converters {
  @TypeConverter
  fun fromMealType(value: MealType): String = value.name

  @TypeConverter
  fun toMealType(value: String): MealType =
    runCatching { MealType.valueOf(value) }.getOrDefault(MealType.LUNCH)

  @TypeConverter
  fun fromFoodSource(value: FoodSource): String = value.name

  @TypeConverter
  fun toFoodSource(value: String): FoodSource =
    runCatching { FoodSource.valueOf(value) }.getOrDefault(FoodSource.MANUAL)
}
