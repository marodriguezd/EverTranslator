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
    fun `notice documents the current version`() {
        val gradle = read("main/build.gradle")
        val versionName = Regex("""versionName "([^"]+)"""").find(gradle)?.groupValues?.get(1)
            ?: throw AssertionError("versionName not found in main/build.gradle")
        val notice = read("NOTICE.md")
        assertTrue("NOTICE.md must document version $versionName", notice.contains(versionName))
    }
}
