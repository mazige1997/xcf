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

    sourceSets {
        getByName("main") {
            java.setSrcDirs(listOf("src/main/java"))
            jniLibs.setSrcDirs(listOf("src/main/jniLibs"))
        }
    }
}

dependencies {
    // WebViewAssetLoader：让 H5 以 https 源加载 assets，规避 file:// 下 ES Module 被 CORS 拦截。
    implementation("androidx.webkit:webkit:1.8.0")
}
