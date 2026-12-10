import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
  alias(libs.plugins.kotlin.serialization)
  alias(libs.plugins.ksp)
  alias(libs.plugins.hilt)
}

android {
  namespace = "com.huang.qingka"
  compileSdk = 36
  buildToolsVersion = "36.1.0"

  defaultConfig {
    applicationId = "com.huang.qingka"
    minSdk = 26
    targetSdk = 36
    versionCode = 6
    versionName = "1.1.4"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  signingConfigs {
    val keystorePropsFile = rootProject.file("keystore.properties")
    val requireReleaseKeystore = providers.gradleProperty("requireReleaseKeystore")
      .map { it.equals("true", ignoreCase = true) }
      .getOrElse(false)
    if (keystorePropsFile.isFile) {
      val props = Properties().apply { keystorePropsFile.inputStream().use(::load) }
      create("release") {
        storeFile = rootProject.file(requireNotNull(props.getProperty("storeFile")) { "keystore.properties 缺少 storeFile" })
        storePassword = requireNotNull(props.getProperty("storePassword")) { "keystore.properties 缺少 storePassword" }
        keyAlias = requireNotNull(props.getProperty("keyAlias")) { "keystore.properties 缺少 keyAlias" }
        keyPassword = requireNotNull(props.getProperty("keyPassword")) { "keystore.properties 缺少 keyPassword" }
      }
    } else if (requireReleaseKeystore) {
      error("已启用 requireReleaseKeystore=true，但未找到 keystore.properties")
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      val releaseSigning = signingConfigs.findByName("release")
      if (releaseSigning == null) {
        logger.warn("未检测到 keystore.properties，release 构建将使用本地 debug 密钥签名（仅限个人侧载测试，上架商店请配置 keystore.properties）。")
      }
      signingConfig = releaseSigning ?: signingConfigs.getByName("debug")
    }
  }

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }

  buildFeatures {
    compose = true
    aidl = false
    buildConfig = true
    shaders = false
  }

  testOptions {
    unitTests.isReturnDefaultValues = true
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
  }
}

kotlin {
  compilerOptions {
    jvmTarget.set(JvmTarget.JVM_17)
  }
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)

  // Lifecycle & Compose
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.hilt.navigation.compose)

  // DI (Hilt)
  implementation(libs.hilt.android)
  ksp(libs.hilt.compiler)

  // Persistence (Room & DataStore)
  implementation(libs.androidx.room.runtime)
  implementation(libs.androidx.room.ktx)
  ksp(libs.androidx.room.compiler)
  implementation(libs.androidx.datastore.preferences)

  // Network & Serialization & Image
  implementation(libs.okhttp)
  implementation(libs.kotlinx.serialization.json)
  implementation(libs.coil.compose)

  // Debug Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Unit Tests
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.okhttp.mockwebserver)

  // Instrumented Tests
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
  androidTestImplementation(libs.androidx.test.espresso.core)
}
