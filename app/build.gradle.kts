@file:Suppress("DEPRECATION")

import java.io.File
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    id("kotlin-parcelize")
    id("com.google.devtools.ksp")

}

// На некоторых машинах Windows java.io.tmpdir ошибочно указывает прямо на
// C:\Windows (сломанные переменные окружения TEMP/TMP), куда у обычного
// пользователя нет прав на запись. Room при компиляции (kapt) распаковывает
// туда нативную sqlite-библиотеку для проверки SQL-запросов и падает с
// AccessDeniedException. Подстраховываемся сами, не трогая настройки системы.
run {
    fun canWriteTo(dir: File): Boolean = try {
        val probe = File(dir, ".zamerpro_tmp_probe_${System.nanoTime()}")
        val created = probe.createNewFile()
        if (created) probe.delete()
        created
    } catch (e: Exception) {
        false
    }

    val currentTmpDir = File(System.getProperty("java.io.tmpdir"))
    val looksBroken = currentTmpDir.name.equals("Windows", ignoreCase = true) ||
        !(currentTmpDir.exists() || currentTmpDir.mkdirs()) ||
        !canWriteTo(currentTmpDir)

    if (looksBroken) {
        val fallback = File(System.getProperty("user.home"), "AppData/Local/Temp")
        if (fallback.exists() || fallback.mkdirs()) {
            System.setProperty("java.io.tmpdir", fallback.absolutePath)
        }
    }
}

val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties()
if (keystorePropertiesFile.exists()) {
    keystoreProperties.load(keystorePropertiesFile.inputStream())
}

// Ключ Яндекс MapKit (см. local.properties.example). Если его нет — экран
// выбора местоположения работает в режиме ручного ввода координат.
val localPropertiesFile = rootProject.file("local.properties")
val localProperties = Properties()
if (localPropertiesFile.exists()) {
    localProperties.load(localPropertiesFile.inputStream())
}
val mapKitApiKey: String = localProperties.getProperty("MAPKIT_API_KEY") ?: ""

// Адрес сервера входа (см. server/README.md). В релизе без него кнопка аккаунта скрыта.
val authBaseUrl: String? = localProperties.getProperty("AUTH_BASE_URL")

android {
    namespace = "com.example.zamerpro"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.zamerpro.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField("String", "MAPKIT_API_KEY", "\"$mapKitApiKey\"")
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "AUTH_BASE_URL", "\"${authBaseUrl ?: "http://10.0.2.2:8080"}\"")
        }
        release {
            buildConfigField("String", "AUTH_BASE_URL", "\"${authBaseUrl.orEmpty()}\"")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // Без keystore.properties релиз не подписывается: debug-ключ для магазина не годится
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

// Запускает kotlinc/kapt на JDK 21 (при необходимости Gradle скачает его сам —
// см. foojay-resolver в settings.gradle.kts). Это НЕ меняет версию байткода
// приложения (её задаёт jvmTarget/compileOptions = 11 выше) — только то, на какой
// JVM работает сам компилятор. Нужно из-за com.yandex.android:maps.mobile: его
// api.jar собран под Java 21, а kapt не может прочитать такой class-файл на JDK 17.
kotlin {
    jvmToolchain(21)
}

dependencies {
    implementation("com.google.code.gson:gson:2.9.1")
    implementation("androidx.compose.material:material-icons-extended-android:1.6.7")
    implementation(libs.core.ktx)
    implementation(libs.material3)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.foundation.layout)
    implementation(libs.androidx.compose.material3)
    val roomVersion = libs.versions.roomKtx.get()
    implementation("androidx.room:room-runtime:$roomVersion")
    ksp("androidx.room:room-compiler:$roomVersion")

    implementation(libs.androidx.room.ktx)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.1")
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("com.yandex.android:maps.mobile:4.45.0-lite")
    implementation("io.coil-kt.coil3:coil-compose:3.0.4")
}
