import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
}

android {
    compileSdk {
        version = release(BuildConstants.COMPILE_SDK) { minorApiLevel = BuildConstants.COMPILE_SDK_MINOR }
    }
    defaultConfig {
        minSdk = BuildConstants.MIN_SDK
        targetSdk = BuildConstants.TARGET_SDK
    }
    compileOptions {
        sourceCompatibility = BuildConstants.JAVA
        targetCompatibility = BuildConstants.JAVA
    }
    testOptions { unitTests.isIncludeAndroidResources = true }
    lint {
        error += listOf("HardcodedText", "MissingTranslation", "ContentDescription", "NewApi")
    }
}

kotlin {
    compilerOptions { jvmTarget = JvmTarget.JVM_11 }
}

// NFR-3: fails the build if this app or any library asks for internet access.
val verifyNoInternet = tasks.register("verifyNoInternet") {
    group = "verification"
    description = "Checks that no merged manifest requests the INTERNET permission."
}
androidComponents {
    onVariants { variant ->
        val perVariant = tasks.register<VerifyNoInternetTask>(
            "verifyNoInternet${variant.name.replaceFirstChar(Char::uppercase)}",
        ) {
            manifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
        verifyNoInternet.configure { dependsOn(perVariant) }
    }
}
tasks.named("check") { dependsOn(verifyNoInternet) }
