package com.marodriguezd.evertranslator.guardrails

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Guardrail tests: the mechanized house rules of this repository, in the
 * style of Project Mountain's architecture guardrails. Each test names the
 * rule it enforces; AGENTS.md only references these mechanisms and keeps
 * prose for what cannot be mechanized.
 *
 * The tests read the repository from disk, so they run identically in the
 * local Gauntlet and in CI (gauntlet.sh step 4).
 */
class GuardrailsTest {

    private val repoRoot: File by lazy {
        var dir = File(System.getProperty("user.dir")).absoluteFile
        repeat(6) {
            if (File(dir, "settings.gradle").exists() && File(dir, ".github").exists()) {
                return@lazy dir
            }
            dir = dir.parentFile ?: throw AssertionError(
                "repository root not found from ${System.getProperty("user.dir")}"
            )
        }
        throw AssertionError("repository root not found from ${System.getProperty("user.dir")}")
    }

    private fun read(relativePath: String): String {
        val file = File(repoRoot, relativePath)
        assertTrue("expected file to exist: $relativePath", file.exists())
        return file.readText()
    }

    @Test
    fun `identity is the maintainer standard`() {
        val gradle = read("main/build.gradle")
        assertTrue(
            "applicationId must be com.marodriguezd.evertranslator",
            gradle.contains("applicationId \"com.marodriguezd.evertranslator\"")
        )
        assertTrue(
            "namespace must be com.marodriguezd.evertranslator",
            gradle.contains("namespace 'com.marodriguezd.evertranslator'")
        )
        assertTrue(
            "dev flavor id must be com.marodriguezd.evertranslator_debug",
            gradle.contains("applicationId \"com.marodriguezd.evertranslator_debug\"")
        )
    }

    @Test
    fun `no ads or firebase anywhere in the build`() {
        val banned = listOf("firebase", "admob", "play-services-ads", "google-services", "mopub")
        listOf("build.gradle", "main/build.gradle").forEach { path ->
            val text = read(path).lowercase()
            banned.forEach { token ->
                assertFalse("$path must not reference '$token'", text.contains(token))
            }
        }
        assertFalse(
            "google-services.json must not exist",
            File(repoRoot, "main/src/dev/google-services.json").exists()
        )
        val manifest = read("main/src/main/AndroidManifest.xml")
        assertFalse(
            "manifest must not declare the AdMob APPLICATION_ID",
            manifest.contains("com.google.android.gms.ads.APPLICATION_ID")
        )
    }

    @Test
    fun `no source file uses the upstream package`() {
        val sourceRoot = File(repoRoot, "main/src/main/java")
        val offenders = sourceRoot.walkTopDown()
            .filter { it.isFile && it.extension == "kt" }
            .filter { it.readText().contains("tw.firemaples.onscreenocr") }
            .map { it.relativeTo(repoRoot).path }
            .toList()
        assertTrue("upstream package still referenced in: $offenders", offenders.isEmpty())
    }

    @Test
    fun `releases are always pre-release`() {
        val workflow = read(".github/workflows/release.yml")
        assertTrue(
            "release.yml must publish with prerelease: true",
            workflow.contains("prerelease: true")
        )
        assertFalse(
            "release.yml must never publish as stable",
            workflow.contains("prerelease: false")
        )
    }

    @Test
    fun `ci runs the gauntlet`() {
        val ci = read(".github/workflows/ci.yml")
        assertTrue("ci.yml must run ./gauntlet.sh", ci.contains("./gauntlet.sh"))
    }

    @Test
    fun `gauntlet steps stay in order`() {
        val script = read("gauntlet.sh")
        val format = script.indexOf("ktlintCheck")
        val lint = script.indexOf("lintDevDebug")
        val tests = script.indexOf("testDevDebugUnitTest")
        val guardrails = script.indexOf("GuardrailsTest")
        assertTrue("gauntlet must start with ktlintCheck", format >= 0)
        assertTrue("lint must come after format", lint > format)
        assertTrue("unit tests must come after lint", tests > lint)
        assertTrue("guardrails must come after unit tests", guardrails > tests)
    }

    @Test
    fun `ui locales are exactly the closed standard set`() {
        // Every source set counts (main, flavors): lint merges them all.
        val localeDirs = File(repoRoot, "main/src").listFiles().orEmpty()
            .filter { it.isDirectory }
            .flatMap { File(it, "res").listFiles().orEmpty().toList() }
            .filter { it.isDirectory }
            .map { it.name }
            .filter { Regex("""values-[a-z]{2}(-r[A-Z]{2})?""").matches(it) }
            .toSet()
        val expected = setOf(
            "values-es",
            "values-de",
            "values-fr",
            "values-it",
            "values-zh-rCN"
        )
        assertTrue(
            "UI locales must be exactly es, de, fr, it, zh-rCN; found: $localeDirs",
            localeDirs == expected
        )
    }

    @Test
    fun `every ui locale has full key parity with the default`() {
        fun keysOf(file: File): Map<String, String> {
            // Entries marked translatable="false" live only in the default
            // file by design (lint Untranslatable), so they are excluded.
            val text = file.readText()
            val stringPattern = Regex(
                """<string name="([^"]+)"([^>]*)>(.*?)</string>""",
                RegexOption.DOT_MATCHES_ALL
            )
            val strings = stringPattern.findAll(text)
                .filter { !it.groupValues[2].contains("translatable=\"false\"") }
                .associate { it.groupValues[1] to it.groupValues[3] }
            val arrayPattern = Regex(
                """<string-array name="([^"]+)"([^>]*)>(.*?)</string-array>""",
                RegexOption.DOT_MATCHES_ALL
            )
            val arrays = arrayPattern.findAll(text)
                .filter { !it.groupValues[2].contains("translatable=\"false\"") }
                .associate {
                    val itemCount = Regex("""<item>""").findAll(it.groupValues[3]).count()
                    it.groupValues[1] to "items:$itemCount"
                }
            return strings + arrays
        }

        fun formatSpecifiers(value: String): List<String> =
            Regex("""%\d*\$?[sd]""").findAll(value).map { it.value }.sorted().toList()

        val base = keysOf(File(repoRoot, "main/src/main/res/values/strings.xml")) +
            keysOf(File(repoRoot, "main/src/main/res/values/strings_guide.xml"))
        listOf("es", "de", "fr", "it", "zh-rCN").forEach { locale ->
            val localized = keysOf(
                File(repoRoot, "main/src/main/res/values-$locale/strings.xml")
            ) + keysOf(
                File(repoRoot, "main/src/main/res/values-$locale/strings_guide.xml")
            )
            assertTrue(
                "values-$locale is missing keys: ${base.keys - localized.keys}",
                (base.keys - localized.keys).isEmpty()
            )
            assertTrue(
                "values-$locale has unknown keys: ${localized.keys - base.keys}",
                (localized.keys - base.keys).isEmpty()
            )
            base.forEach { (key, value) ->
                val localizedValue = localized.getValue(key)
                if (!value.startsWith("items:")) {
                    assertTrue(
                        "values-$locale/$key format specifiers differ: " +
                            "${formatSpecifiers(value)} vs ${formatSpecifiers(localizedValue)}",
                        formatSpecifiers(value) == formatSpecifiers(localizedValue)
                    )
                } else {
                    assertTrue(
                        "values-$locale/$key array size differs: $value vs $localizedValue",
                        value == localizedValue
                    )
                }
            }
        }
    }

    @Test
    fun `lang code and name arrays stay aligned in every locale`() {
        // OCR and translation pickers zip a code array and a name array by
        // index; a size drift in any locale would crash or mislabel
        // languages at runtime. Languages disabled upstream are commented
        // out in the XML, so comments are stripped before counting (a raw
        // text count would include the disabled items).
        // Only pairs the app actually reads are listed: the Google
        // Translate and ML Kit script arrays were deleted as unused
        // resources (Decision 12), so their pairs left with them.
        val pairs = listOf(
            "google_MLKit_translationLangCode_iso6391" to
                "google_MLKit_translationLangName",
            "microsoft_translationLangCode_iso639_iso3166" to
                "microsoft_translationLangName",
            "mymemory_translationLangCode_iso639_iso3166" to
                "mymemory_translationLangName",
            "lang_ocr_google_mlkit_code_bcp_47" to "lang_ocr_google_mlkit_name",
            "lang_ocr_tesseract_code_iso6393" to "lang_ocr_tesseract_name",
            "lang_ocr_tesseract_display_code_iso6391" to "lang_ocr_tesseract_name"
        )

        fun arraySizes(resDir: File): Map<String, Int> {
            val sizes = mutableMapOf<String, Int>()
            val commentPattern = Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)
            val arrayPattern = Regex(
                """<string-array name="([^"]+)"[^>]*>(.*?)</string-array>""",
                RegexOption.DOT_MATCHES_ALL
            )
            resDir.listFiles().orEmpty()
                .filter { it.isFile && it.name.startsWith("lang_") }
                .filter { it.extension == "xml" }
                .forEach { file ->
                    val text = file.readText().replace(commentPattern, "")
                    arrayPattern.findAll(text).forEach { match ->
                        val items = Regex("""<item>""").findAll(match.groupValues[2])
                        sizes[match.groupValues[1]] = items.count()
                    }
                }
            return sizes
        }

        // Only the main source set carries the lang arrays. Scanning every
        // source set and keying by directory name was a real bug: the dev
        // flavor also has a res/values (only the dev app name, no lang
        // arrays), and with associate-by-name plus the unspecified order
        // of listFiles(), the empty dev map sometimes won as "values" and
        // the default sizes vanished — the failure depended on the
        // filesystem's directory order, so CI on master failed while the
        // same tree passed on a branch checkout.
        val byDir = File(repoRoot, "main/src/main/res").listFiles().orEmpty()
            .filter { it.isDirectory && it.name.startsWith("values") }
            .associate { it.name to arraySizes(it) }
        val defaultSizes = byDir.getValue("values")

        pairs.forEach { (codeArray, nameArray) ->
            val codeSize = defaultSizes[codeArray]
            assertTrue("default values must define $codeArray", codeSize != null)
            assertTrue(
                "default $nameArray (${defaultSizes[nameArray]}) " +
                    "must match $codeArray ($codeSize)",
                defaultSizes[nameArray] == codeSize
            )
            byDir.forEach { (dir, sizes) ->
                val localized = sizes[nameArray] ?: return@forEach
                assertTrue(
                    "$dir $nameArray ($localized) must match $codeArray ($codeSize)",
                    localized == codeSize
                )
            }
        }
    }

    @Test
    fun `clickable corners come from shape appearances, not hand-drawn shapes`() {
        // Visual finesse pass, decision D1 (23 Dec 2026): clickable corners
        // are ShapeAppearance tokens (ShapeAppearance.EverTranslator.*).
        // Hand-drawn <shape> drawables with corners are legacy; the ones
        // below are scheduled for removal by the named finesse pieces, and
        // the list must shrink with them — no new cornered shape drawable
        // may appear, and stale entries must leave the list.
        val legacyCorneredShapes = setOf(
            "bg_floating_bar_btn.xml", // piece 2: native buttons
            "bg_floating_bar_menu.xml", // piece 2: native buttons
            "bg_text_info_search_btn.xml", // piece 2: native buttons
            "bg_web_view.xml", // piece 2: frame of the same surface as its button strip
            "bg_spinner.xml" // piece 4: native language selector
        )
        val drawableDir = File(repoRoot, "main/src/main/res/drawable")
        val cornered = drawableDir.listFiles().orEmpty()
            .filter { it.isFile && it.extension == "xml" }
            .filter { it.readText().contains("<corners") }
            .map { it.name }
            .toSet()
        assertTrue(
            "cornered shape drawables must be exactly the legacy set; " +
                "found: $cornered, legacy: $legacyCorneredShapes",
            cornered == legacyCorneredShapes
        )
    }

    @Test
    fun `notice documents the current version`() {
        val gradle = read("main/build.gradle")
        val versionName = Regex("""versionName "([^"]+)"""").find(gradle)?.groupValues?.get(1)
            ?: throw AssertionError("versionName not found in main/build.gradle")
        val notice = read("NOTICE.md")
        assertTrue("NOTICE.md must document version $versionName", notice.contains(versionName))
    }
}
