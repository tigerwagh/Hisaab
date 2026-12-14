plugins {
    alias(libs.plugins.hisaab.jvm.library)
}

dependencies {
    api(libs.kotlinx.coroutines.core)
    implementation(libs.javax.inject)

    testFixturesApi(libs.kotlinx.coroutines.test)
    testImplementation(libs.junit)
    testImplementation(libs.truth)
    testImplementation(libs.turbine)
    testImplementation(libs.kotlinx.serialization.json)
}

// CODING-STANDARDS §9: shared helpers are fully covered, the rest of domain at least 85%.
kover {
    reports {
        verify {
            rule("domain overall") { minBound(85) }
        }
    }
}
