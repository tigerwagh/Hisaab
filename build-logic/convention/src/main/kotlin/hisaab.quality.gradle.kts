// ktlint and detekt, run once over the whole repo as plain command-line tools.
plugins {
    base
}

val ktlint: Configuration = configurations.create("ktlint")
val detekt: Configuration = configurations.create("detekt") {
    // A command-line tool on a normal JVM: without this Gradle can't choose between Android and JVM variants.
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(
            TargetJvmEnvironment.TARGET_JVM_ENVIRONMENT_ATTRIBUTE,
            objects.named(TargetJvmEnvironment.STANDARD_JVM),
        )
    }
}

dependencies {
    ktlint(catalogLibrary("ktlint-cli")) {
        attributes { attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL)) }
    }
    detekt(catalogLibrary("detekt-cli"))
}

val modules = listOf("domain", "data", "app")
val kotlinFiles = fileTree(rootDir) {
    modules.forEach { include("$it/src/**/*.kt") }
}

val ktlintCheck = tasks.register<JavaExec>("ktlintCheck") {
    group = "verification"
    description = "Checks Kotlin formatting."
    inputs.files(kotlinFiles, file(".editorconfig"))
    outputs.upToDateWhen { true }
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args(modules.map { "$it/src/**/*.kt" })
}

tasks.register<JavaExec>("ktlintFormat") {
    group = "formatting"
    description = "Fixes Kotlin formatting."
    classpath = ktlint
    mainClass = "com.pinterest.ktlint.Main"
    args("-F")
    args(modules.map { "$it/src/**/*.kt" })
}

val detektCheck = tasks.register<JavaExec>("detekt") {
    group = "verification"
    description = "Runs static analysis."
    inputs.files(kotlinFiles, file("config/detekt/detekt.yml"))
    outputs.upToDateWhen { true }
    classpath = detekt
    mainClass = "dev.detekt.cli.Main"
    modules.forEach { args("--input", "$it/src") }
    args("--config", "config/detekt/detekt.yml", "--build-upon-default-config")
}

tasks.named("check") { dependsOn(ktlintCheck, detektCheck) }
