package com.girish.hisaab.architecture

import com.lemonappdev.konsist.api.Konsist
import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** The rules of CODING-STANDARDS §3, checked on every build. */
class ArchitectureTest {
    private val files = Konsist.scopeFromProduction().files.filter { "/src/main/" in it.path }
    private val app = files.filter { "/app/src/" in it.path }
    private val domain = files.filter { "/domain/src/" in it.path }
    private val data = files.filter { "/data/src/" in it.path }
    private val viewModels = app.filter { it.name.endsWith("ViewModel") }

    @Test
    fun scope_allModules_found() {
        assertEquals(listOf(true, true, true), listOf(app, domain, data).map { it.isNotEmpty() })
    }

    @Test
    fun domain_imports_noAndroid() =
        assertNone(domain.filter { it.imports("android.", "androidx.", "com.girish.hisaab.data", "com.google.") })

    @Test
    fun data_imports_noApp() =
        assertNone(
            data.filter { file ->
                file.importNames().any { it.startsWith(ROOT) && !it.isFrom("data", "domain") }
            },
        )

    @Test
    fun feature_imports_noOtherFeature() = assertNone(
        app.filter { file ->
            val own = file.path.substringAfter("/feature/", "").substringBefore('/')
            own.isNotEmpty() &&
                file.importNames().any { it.startsWith("$ROOT.feature.") && !it.startsWith("$ROOT.feature.$own.") }
        },
    )

    @Test
    fun feature_folder_hasFiveFiles() {
        val folders = app.filter { "/feature/" in it.path }.groupBy { it.path.substringBeforeLast('/') }
        val incomplete = folders.filterValues { files ->
            FEATURE_FILES.any { suffix -> files.none { it.name.endsWith(suffix) } }
        }
        assertEquals(emptySet<String>(), incomplete.keys)
    }

    @Test
    fun screens_imports_noUseCaseOrRepository() = assertNone(
        app.filter { it.name.endsWith("Screen") }.filter { file ->
            file.importNames().any { it.endsWith("UseCase") || it.endsWith("Repository") || it.endsWith("ViewModel") }
        },
    )

    @Test
    fun viewModels_imports_noDaoContextOrNotifications() = assertNone(
        viewModels.filter { file ->
            file.importNames().any {
                it.endsWith("Dao") || it == "android.content.Context" || it.endsWith("NotificationManager") ||
                    it.endsWith("NotificationManagerCompat")
            }
        },
    )

    @Test
    fun workManager_enqueue_onlyInWorkScheduler() = assertOnlyIn("WorkScheduler", app, Regex("""\.enqueue\w*\("""))

    @Test
    fun notifications_built_onlyInNotificationFactory() =
        assertOnlyIn("NotificationFactory", app, Regex("""NotificationCompat\.Builder\("""))

    @Test
    fun entities_used_onlyInData() = assertNone(app.filter { file -> file.importNames().any { it.endsWith("Entity") } })

    @Test
    fun clock_read_onlyInSystemClock() = assertOnlyIn(
        "SystemClock",
        files,
        Regex("""System\.currentTimeMillis|(Instant|LocalDate|LocalTime|LocalDateTime|ZonedDateTime)\.now\("""),
    )

    @Test
    fun money_type_neverDoubleOrFloat() =
        assertNone(domain.filter { Regex("""\b(Double|Float)\b|toDouble\(|toFloat\(""").containsMatchIn(it.code()) })

    @Test
    fun logging_privateText_neverUsed() = assertNone(
        files.filter { Regex("""android\.util\.Log|\bprintln\(|printStackTrace""").containsMatchIn(it.code()) },
    )

    @Test
    fun code_shortcuts_neverUsed() =
        assertNone(
            files.filter {
                Regex("""GlobalScope|fallbackToDestructiveMigration|!!""").containsMatchIn(it.code())
            },
        )

    @Test
    fun features_colorsAndSizes_comeFromTheme() = assertNone(
        app.filter { "/feature/" in it.path }
            .filter { Regex("""Color\(0x|\b\d+\.(dp|sp)\b""").containsMatchIn(it.code()) },
    )

    @Test
    fun files_names_sayWhatTheyHold() =
        assertNone(files.filter { it.name in setOf("Utils", "Helpers", "Extensions", "Common", "Misc") })

    @Test
    fun domainUtil_file_hasTest() {
        val tests = Konsist.scopeFromTest().files.map { it.name }.toSet()
        assertNone(domain.filter { "/util/" in it.path }.filterNot { "${it.name}Test" in tests })
    }

    private fun assertOnlyIn(owner: String, files: List<KoFileDeclaration>, use: Regex) =
        assertNone(files.filter { use.containsMatchIn(it.code()) && it.name != owner })

    private fun assertNone(files: List<KoFileDeclaration>) =
        assertEquals(emptyList<String>(), files.map { File(it.path).name })

    private fun KoFileDeclaration.importNames() = imports.map { it.name }

    private fun KoFileDeclaration.imports(vararg prefixes: String) =
        importNames().any { name -> prefixes.any(name::startsWith) }

    private fun String.isFrom(vararg modules: String) = modules.any { startsWith("$ROOT.$it.") }

    /** The file without comments, which may mention what isn't allowed. */
    private fun KoFileDeclaration.code() = text.replace(Regex("""/\*[\s\S]*?\*/|//.*"""), "")

    private companion object {
        const val ROOT = "com.girish.hisaab"
        val FEATURE_FILES = listOf("Route", "Screen", "ViewModel", "UiState", "Action")
    }
}
