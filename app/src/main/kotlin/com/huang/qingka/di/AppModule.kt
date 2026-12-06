package com.huang.qingka.di

import android.content.Context
import androidx.room.Room
import com.huang.qingka.data.ai.AiVisionClient
import com.huang.qingka.data.db.AppDatabase
import com.huang.qingka.data.db.ExerciseDao
import com.huang.qingka.data.db.FoodDao
import com.huang.qingka.data.db.WeightDao
import com.huang.qingka.data.prefs.KeyCipher
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

  @Provides
  @Singleton
  fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
    Room.databaseBuilder(context, AppDatabase::class.java, "qingka.db")
      .addMigrations(AppDatabase.MIGRATION_1_2)
      .fallbackToDestructiveMigration(false)
      .build()

  @Provides
  fun provideFoodDao(db: AppDatabase): FoodDao = db.foodDao()

  @Provides
  fun provideWeightDao(db: AppDatabase): WeightDao = db.weightDao()

  @Provides
  fun provideExerciseDao(db: AppDatabase): ExerciseDao = db.exerciseDao()

  @Provides
  @Singleton
  fun provideKeyCipher(): KeyCipher = KeyCipher()

  @Provides
  @Singleton
  fun provideJson(): Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
  }

  @Provides
  @Singleton
  fun provideOkHttpClient(): OkHttpClient = OkHttpClient.Builder().build()

  @Provides
  @Singleton
  fun provideAiVisionClient(httpClient: OkHttpClient, json: Json): AiVisionClient =
    AiVisionClient(httpClient, json)
}
