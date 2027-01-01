plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
}

val releaseKeystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
val hasReleaseKeystore = file(releaseKeystorePath).exists()
val derivedVersionCode = providers.environmentVariable("VERSION_CODE").orNull?.toIntOrNull()
    ?: providers.exec {
        commandLine("git", "rev-list", "--count", "HEAD")
        isIgnoreExitValue = true
    }.standardOutput.asText.map { it.trim().toIntOrNull()?.coerceAtLeast(1) ?: 1 }.getOrElse(1)
// ABI splits are a release-size optimisation only; debug builds stay a
// single universal APK that installs on any emulator or device.
val releaseRequested = gradle.startParameter.taskNames.any {
  it.substringAfterLast(':').lowercase().contains("release")
}

android {
  namespace = "com.mavo.app"
    compileSdk = 37

  defaultConfig {
    applicationId = "com.mavo.app"
    minSdk = 24
    targetSdk = 35
      versionCode = derivedVersionCode
    versionName = "0.0.01"
    vectorDrawables.useSupportLibrary = true

    resourceConfigurations += listOf("en")
  }

  signingConfigs {
    create("release") {
      storeFile = file(releaseKeystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
  }

  buildTypes {
    release {
      isCrunchPngs = true
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (hasReleaseKeystore) {
        signingConfig = signingConfigs.getByName("release")
      }
    }
    debug {
      isCrunchPngs = false
    }
  }
  splits {
    abi {
      isEnable = releaseRequested
      reset()
      include("armeabi-v7a", "arm64-v8a", "x86_64")
      isUniversalApk = false
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
    isCoreLibraryDesugaringEnabled = true
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
  packaging {
    jniLibs {
      useLegacyPackaging = false
    }
    resources {
      excludes += setOf(
        "META-INF/AL2.0",
        "META-INF/DEPENDENCIES",
        "META-INF/LGPL2.1",
        "META-INF/LICENSE",
        "META-INF/LICENSE.md",
        "META-INF/NOTICE",
        "META-INF/NOTICE.md",
        "META-INF/*.kotlin_module"
      )
    }
  }
}

kotlin {
  jvmToolchain(17)
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
  compilerOptions {
    jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
  }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.composables.icons.lucide)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material3.windowsizeclass)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation("androidx.core:core-splashscreen:1.0.1")
  implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.sqlite)
    implementation(libs.androidx.sqlite.ktx)
    // Cross-platform encrypted SQLite engine (Android now; same AES-256 SQLCipher format for future iOS/Desktop/macOS/Linux targets).
    implementation(libs.sqlcipher.android)
  implementation(libs.coil.compose)
    implementation("com.github.zainkhalid91.compose-loaders:loaders:0.3.0")
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.play.services.mlkit.text.recognition)
  implementation(libs.play.services.location)
  testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.uiautomator)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  coreLibraryDesugaring(libs.desugar.jdk.libs)
}

ksp {
  arg("room.schemaLocation", "$projectDir/schemas")
}

