import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.library")
}

android {
    compileSdk {
        version = release(BuildConstants.COMPILE_SDK) { minorApiLevel = BuildConstants.COMPILE_SDK_MINOR }
    }
    defaultConfig { minSdk = BuildConstants.MIN_SDK }
    compileOptions {
        sourceCompatibility = BuildConstants.JAVA
        targetCompatibility = BuildConstants.JAVA
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_11 }
}
