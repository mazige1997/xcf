plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

android {
    namespace = "io.xcf.shell"
    compileSdk = 35

    defaultConfig {
        applicationId = "io.xcf.shell"
        minSdk = 24
        targetSdk = 35
        versionCode = 200
        versionName = "2.0.0"
    }

    // 最终产物按 ABI 分开：64 位 arm64-v8a 与 32 位 armeabi-v7a 各一个 APK。
    // 注意：AGP 不允许 defaultConfig.ndk.abiFilters 与 splits.abi 同时设置；
    // ABI 范围完全由下方 splits 控制，jniLibs 中两个架构的 so 会分别打进对应 APK。
    splits {
        abi {
            isEnable = true
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }

    buildTypes {
        release {
            // 与官方示例一致开启 R8 代码压缩与资源压缩，显著减小 APK 体积。
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.03")
    implementation(composeBom)

    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    // 仅用 core（约 40 个常用图标）；Explore/Fullscreen 已在 ui/components/AppIcons.kt 自定义。
    // extended 会把数千个图标全部编进 dex（实测 classes.dex 30MB+），是 APK 体积主因。
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.material3:material3-window-size-class")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.1")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.coil-kt:coil-compose:2.6.0")

    // Media3 ExoPlayer（对齐官方 Jetcaster 示例的硬件解码方案）：
    // 默认走 MediaCodec 硬件解码，相比 VideoView 的系统 MediaPlayer（日志证实走软件解码）更省电流畅。
    // 官方用 1.10.1，但它要求 minCompileSdk=36；本项目 compileSdk=35 / AGP 8.6.1，
    // 故取兼容 35 的最高版本 1.9.0（API 与官方示例一致，同为 ExoPlayer + PlayerSurface）。
    val media3Version = "1.9.0"
    implementation("androidx.media3:media3-exoplayer:$media3Version")
    implementation("androidx.media3:media3-ui-compose:$media3Version")

    implementation("androidx.metrics:metrics-performance:1.0.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
