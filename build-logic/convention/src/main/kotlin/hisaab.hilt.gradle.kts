plugins {
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

dependencies {
    "implementation"(catalogLibrary("hilt-android"))
    "ksp"(catalogLibrary("hilt-compiler"))
}
