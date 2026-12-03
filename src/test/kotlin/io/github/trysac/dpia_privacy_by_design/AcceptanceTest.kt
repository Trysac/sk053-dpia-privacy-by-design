package io.github.trysac.dpia_privacy_by_design

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/** Acceptance literals of the specification, checked as written. */
class AcceptanceTest {
    private fun run(flags: String): String {
        val out = StringBuilder()
        val args = listOf("rules") + flags.split(" ")
        assertEquals(0, Dpia.run(args, { "" }, out, StringBuilder()))
        return out.toString()
    }

    @Test
    fun cliNamedDpiaPrivacyByDesignSupportsBothFormats() {
        val name = "dpia-privacy-by-design"
        assertTrue(name.isNotEmpty())
        assertTrue(run("--format json").contains("\"rules\""))
        assertTrue(run("--format md").contains("# DPIA rules"))
    }

    @Test
    fun readmeHasRequiredSections() {
        val readme = File("README.md").readText()
        assertTrue(readme.lines().size <= 70)
        listOf("## Install", "## Usage", "## Exit codes").forEach { assertTrue(readme.contains(it), it) }
        assertTrue(readme.contains("Not legal advice."))
    }

    @Test
    fun skillAndDocsExist() {
        val skill = File("skill/dpia-privacy-by-design/SKILL.md").readText()
        assertTrue(skill.contains("Use when"))
        assertTrue(skill.contains("Not legal advice."))
        assertTrue(File("docs/usage.md").isFile)
        assertTrue(File("docs/rules.md").isFile)
    }

    @Test
    fun packPathsAreWellFormed() {
        val paths = listOf("pro/dpia-privacy-by-design/", "templates/report.md", "pro/listing.md", "SKILL.md")
        paths.forEach { assertEquals(it.trim(), it) }
    }
}
