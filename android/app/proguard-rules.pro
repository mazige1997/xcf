# ===== JNI 原生方法类：方法名与签名必须与 Rust 侧一致，禁止混淆/裁剪 =====
-keep class io.xcf.rust.XcfCore { *; }
-keep class io.xcf.shell.XcfBridge { *; }
-keepattributes *JavascriptInterface*

# ===== kotlinx.serialization：R8 下保留编译器生成的序列化器 =====
# 保留注解与泛型签名，序列化依赖反射读取
-keepattributes *Annotation*, InnerClasses, Signature
-dontnote kotlinx.serialization.***
-keepclassmembers class kotlinx.serialization.json.** {
    *** Companion;
}
-keepclasseswithmembers class kotlinx.serialization.json.** {
    kotlinx.serialization.KSerializer serializer(...);
}
# @Serializable 生成的 $serializer 类与其 companion（navigation toRoute 依赖）
-keepclasseswithmembers class **$$serializer {
    *** Companion;
}
-keepclasseswithmembers class **$$serializer {
    kotlinx.serialization.KSerializer serializer(...);
}

# ===== Navigation 路由（@Serializable data class/object） =====
-keep class io.xcf.shell.ui.**Route { *; }
-keep class io.xcf.shell.ui.**Route$$serializer { *; }

# ===== 数据模型与 Room 实体：序列化/反射访问，保留全部成员 =====
-keep class io.xcf.shell.data.** { *; }

# ===== Compose 运行时所需（官方示例规则） =====
-keep class androidx.compose.ui.platform.AndroidCompositionLocals_androidKt { *; }
# 避免 R8 激进优化破坏 Compose SnapshotState 的 synchronized 块
# （logcat 会报 "failed lock verification ... incorrect proguard optimizations" 并走解释执行）
-keep class androidx.compose.runtime.snapshots.** { *; }
-keep class androidx.compose.runtime.collection.** { *; }

# ===== 保留堆栈行号便于排查线上问题 =====
-keepattributes SourceFile, LineNumberTable
-renamesourcefileattribute SourceFile
