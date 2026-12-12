plugins {
    id("com.android.application")
}

android {
    namespace = "io.xcf.shell"
    compileSdk = 34

    defaultConfig {
        applicationId = "io.xcf.shell"
        minSdk = 24
        targetSdk = 34
        versionCode = 100
        versionName = "1.0.0"

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            // CI 中直接产出可安装 APK；如需正式签名，替换为自己的 signingConfig。
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packagingOptions {
        pickFirst("lib/*/libc++_shared.so")
        pickFirst("**/liblynx.so")
    }

    sourceSets {
        getByName("main") {
            java.setSrcDirs(listOf("src/main/java"))
            jniLibs.setSrcDirs(listOf("src/main/jniLibs"))
        }
    }
}

dependencies {
    // Lynx 引擎（Maven Central 正式版，与 ReactLynx 4.2 bundle 配套）
    implementation("org.lynxsdk.lynx:lynx:4.2.0")
    implementation("org.lynxsdk.lynx:lynx-jssdk:4.2.0")
    implementation("org.lynxsdk.lynx:lynx-trace:4.2.0")
    implementation("org.lynxsdk.lynx:primjs:4.2.1")

    // Lynx Service：图片 / 日志 / HTTP
    implementation("org.lynxsdk.lynx:lynx-service-image:4.2.0")
    implementation("org.lynxsdk.lynx:lynx-service-log:4.2.0")
    implementation("org.lynxsdk.lynx:lynx-service-http:4.2.0")

    // ImageService 依赖 Fresco
    implementation("com.facebook.fresco:fresco:2.3.0")
    implementation("com.facebook.fresco:animated-gif:2.3.0")
    implementation("com.facebook.fresco:animated-webp:2.3.0")
    implementation("com.facebook.fresco:webpsupport:2.3.0")
    implementation("com.facebook.fresco:animated-base:2.3.0")
    implementation("com.squareup.okhttp3:okhttp:4.9.0")

    implementation("androidx.appcompat:appcompat:1.0.0")
    implementation("androidx.core:core:1.6.0")
}
