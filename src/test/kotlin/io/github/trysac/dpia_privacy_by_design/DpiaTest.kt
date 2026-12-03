package io.github.trysac.dpia_privacy_by_design

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

private class Run(
    val code: Int,
    val out: String,
    val err: String,
)

private val BASE_LINES =
    listOf(
        "purpose: Send order confirmation emails",
        "lawful_basis: contract",
        "data:",
        "  - email address",
        "subjects:",
        "  - customers",
        "retention: 12 months",
    )

private fun doc(vararg extra: String): String = (BASE_LINES + extra).joinToString("\n")

private fun without(prefix: String): String = BASE_LINES.filterNot { it.startsWith(prefix) }.joinToString("\n")

private fun exec(
    content: String?,
    vararg args: String,
): Run {
    val out = StringBuilder()
    val err = StringBuilder()
    val code = Dpia.run(args.toList(), { content ?: fail("input_not_found", "missing") }, out, err)
    return Run(code, out.toString(), err.toString())
}

private val HEALTH = arrayOf("data:", "  - health records")

/** End-to-end and unit tests of the CLI. */
class DpiaTest {
    @Test
    fun trivialProcessingNeedsNoDpia() {
        val r = exec(doc(), "check", "p.yaml")
        assertEquals(0, r.code)
        assertTrue(r.out.contains("DPIA required: no"))
        val json = exec(doc(), "check", "p.yaml", "--format", "json")
        assertTrue(json.out.contains("\"needs_dpia\":false"))
    }

    @Test
    fun r01PurposeMissing() {
        val pos = exec(without("purpose"), "check", "p.yaml")
        assertEquals(1, pos.code)
        assertTrue(pos.out.contains("SK053-R01"))
        assertFalse(exec(doc(), "check", "p.yaml").out.contains("SK053-R01"))
    }

    @Test
    fun r02LawfulBasisMissing() {
        val pos = exec(without("lawful_basis"), "check", "p.yaml")
        assertEquals(1, pos.code)
        assertTrue(pos.out.contains("SK053-R02"))
        assertFalse(exec(doc(), "check", "p.yaml").out.contains("SK053-R02"))
    }

    @Test
    fun r03SpecialCategoryWithoutSafeguard() {
        val pos = exec(doc(*HEALTH), "check", "p.yaml")
        assertEquals(1, pos.code)
        assertTrue(pos.out.contains("SK053-R03"))
        val neg = exec(doc(*HEALTH, "safeguards: encryption and access control"), "check", "p.yaml")
        assertFalse(neg.out.contains("SK053-R03"))
    }

    @Test
    fun r04TransferWithoutMechanism() {
        val pos = exec(doc("transfers:", "  - US"), "check", "p.yaml")
        assertTrue(pos.out.contains("SK053-R04"))
        val neg =
            exec(doc("transfers:", "  - US", "transfer_mechanism: standard contractual clauses"), "check", "p.yaml")
        assertFalse(neg.out.contains("SK053-R04"))
    }

    @Test
    fun r05RetentionWithoutPeriod() {
        val pos = exec(without("retention"), "check", "p.yaml")
        assertEquals(1, pos.code)
        assertTrue(pos.out.contains("SK053-R05"))
        assertFalse(exec(doc(), "check", "p.yaml").out.contains("SK053-R05"))
    }

    @Test
    fun r06AutomatedDecisionWithoutReview() {
        val pos = exec(doc("automated_decision: true"), "check", "p.yaml")
        assertTrue(pos.out.contains("SK053-R06"))
        val neg = exec(doc("automated_decision: true", "human_review: true"), "check", "p.yaml")
        assertFalse(neg.out.contains("SK053-R06"))
    }

    @Test
    fun r07HighRiskWithoutMeasure() {
        val pos = exec(doc(*HEALTH, "safeguards: encryption"), "check", "p.yaml")
        assertEquals(1, pos.code)
        assertTrue(pos.out.contains("SK053-R07"))
        val neg =
            exec(
                doc(
                    *HEALTH,
                    "safeguards: encryption",
                    "measures:",
                    "  - special_category: periodic access review",
                ),
                "check",
                "p.yaml",
            )
        assertEquals(0, neg.code)
        assertFalse(neg.out.contains("SK053-R07"))
    }

    @Test
    fun r07MediumRiskWithoutMeasureIsNotAFinding() {
        val r = exec(doc("large_scale: true"), "check", "p.yaml")
        assertEquals(0, r.code)
        assertFalse(r.out.contains("SK053-R07"))
    }

    @Test
    fun residualRiskReflectsMeasures() {
        val bare = exec(doc(*HEALTH, "safeguards: encryption"), "draft", "p.yaml", "--format", "json")
        assertTrue(bare.out.contains("\"residual\":\"high\""))
        val treated =
            exec(
                doc(*HEALTH, "safeguards: encryption", "measures:", "  - special_category: encrypt at rest"),
                "draft",
                "p.yaml",
                "--format",
                "json",
            )
        assertEquals(0, treated.code)
        assertTrue(treated.out.contains("\"residual\":\"medium\""))
        assertTrue(treated.out.contains("\"mitigated\":true"))
        assertTrue(treated.out.contains("\"owner\":\"unassigned\""))
    }

    @Test
    fun unkeyedMeasureAppliesToEveryRisk() {
        val r =
            exec(
                doc(*HEALTH, "safeguards: encryption", "owner: Privacy lead", "measures:", "  - review quarterly"),
                "draft",
                "p.yaml",
            )
        assertEquals(0, r.code)
        assertTrue(r.out.contains("- special_category (owner: Privacy lead): review quarterly"))
    }

    @Test
    fun draftMarkdownHasEverySection() {
        val r = exec(doc(*HEALTH, "large_scale: yes", "subjects:", "  - children"), "draft", "p.yaml")
        val headings =
            listOf(
                "## 1. Legal framework",
                "## 2. Purpose",
                "## 3. Lawful basis",
                "## 4. Data and data subjects",
                "## 5. Retention and transfers",
                "## 6. Risks",
                "## 7. Measures and owners",
                "## 8. Residual risk",
                "## 9. Findings",
            )
        headings.forEach { assertTrue(r.out.contains(it), it) }
        assertTrue(r.out.contains("UNMITIGATED"))
        assertTrue(r.out.contains("NO MEASURE"))
        assertTrue(r.out.contains("vulnerable_subjects"))
    }

    @Test
    fun draftWithoutRisksSaysSo() {
        val r = exec(doc(), "draft", "p.yaml")
        assertEquals(0, r.code)
        assertTrue(r.out.contains("do not indicate a full DPIA"))
        assertTrue(r.out.contains("No risks to treat."))
        assertTrue(r.out.contains("No findings."))
    }

    @Test
    fun regimeSelectsLegalFramework() {
        val pe = exec(doc(), "draft", "p.yaml", "--regime", "pe29733")
        assertTrue(pe.out.contains("Law 29733"))
        assertFalse(pe.out.contains("GDPR"))
        val eu = exec(doc(), "draft", "p.yaml", "--regime", "gdpr")
        assertTrue(eu.out.contains("Article 35"))
        assertFalse(eu.out.contains("29733"))
        val both = exec(doc(), "draft", "p.yaml")
        assertTrue(both.out.contains("GDPR") && both.out.contains("29733"))
    }

    @Test
    fun everyOutputCarriesNoticeAndDate() {
        val runs =
            listOf(
                exec(doc(), "check", "p.yaml"),
                exec(doc(), "check", "p.yaml", "--format", "json"),
                exec(doc(), "draft", "p.yaml"),
                exec(doc(), "draft", "p.yaml", "--format", "json"),
                exec(null, "rules"),
                exec(null, "rules", "--format", "json"),
            )
        for (r in runs) {
            assertEquals(0, r.code)
            assertTrue(r.out.contains("Not legal advice."))
            assertTrue(r.out.contains("2026-12-03"))
        }
    }

    @Test
    fun rulesListEveryRule() {
        assertEquals(7, RULES.size)
        val md = exec(null, "rules").out
        val json = exec(null, "rules", "--format", "json").out
        RULES.forEach {
            assertTrue(md.contains(it.id))
            assertTrue(json.contains(it.id))
        }
    }

    @Test
    fun outputIsByteIdenticalAcrossRuns() {
        val input = doc(*HEALTH, "transfers:", "  - US")
        for (format in listOf("json", "md")) {
            val first = exec(input, "draft", "p.yaml", "--format", format)
            val second = exec(input, "draft", "p.yaml", "--format", format)
            assertEquals(first.out, second.out)
        }
    }

    @Test
    fun usageErrorsExitTwo() {
        val cases =
            listOf(
                listOf(),
                listOf("bogus"),
                listOf("check"),
                listOf("check", "p.yaml", "extra.yaml"),
                listOf("check", "p.yaml", "--nope"),
                listOf("check", "p.yaml", "--regime"),
                listOf("check", "p.yaml", "--regime", "xx"),
                listOf("check", "p.yaml", "--format", "xml"),
                listOf("rules", "p.yaml"),
            )
        for (args in cases) {
            val r = exec(doc(), *args.toTypedArray())
            assertEquals(2, r.code, args.toString())
            assertTrue(r.err.contains("error[usage]"))
        }
    }

    @Test
    fun invalidInputExitsTwo() {
        assertTrue(exec("", "check", "p.yaml").err.contains("empty_document"))
        assertTrue(exec("# only a comment\n", "check", "p.yaml").err.contains("empty_document"))
        assertTrue(exec("just text", "check", "p.yaml").err.contains("invalid_yaml"))
        assertTrue(exec("- x", "check", "p.yaml").err.contains("invalid_yaml"))
        assertTrue(exec("  foo: bar", "check", "p.yaml").err.contains("invalid_yaml"))
        assertTrue(exec(null, "check", "p.yaml").err.contains("input_not_found"))
        assertEquals(2, exec("a: " + "x".repeat(MAX_INPUT_CHARS + 1), "check", "p.yaml").code)
        val many = (1..MAX_LINES + 1).joinToString("\n") { "k$it: v" }
        assertTrue(exec(many, "check", "p.yaml").err.contains("input_too_large"))
    }

    @Test
    fun parsesInlineListsQuotesAndComments() {
        val dq = '"'
        val p =
            parseProcessing(
                "# comment\ndata: [email, 'health records', ]\npurpose: ${dq}Hello$dq\n" +
                    "flag: yes\nempty:\nitems:\n  -\n  - a\n",
            )
        assertEquals(listOf("email", "health records"), p.list("data"))
        assertEquals("Hello", p.text("purpose"))
        assertTrue(p.flag("flag"))
        assertFalse(p.flag("purpose"))
        assertFalse(p.has("empty"))
        assertEquals(listOf("a"), p.list("items"))
    }

    @Test
    fun levelsFollowScores() {
        assertEquals("low", levelOf(1))
        assertEquals("low", levelOf(3))
        assertEquals("medium", levelOf(4))
        assertEquals("medium", levelOf(6))
        assertEquals("high", levelOf(7))
        assertEquals("high", levelOf(9))
    }

    @Test
    fun escapesJsonStrings() {
        val quote = '"'
        val slash = '\\'
        assertEquals("${quote}a$slash${quote}b$quote", jsonString("a${quote}b"))
        assertEquals("$quote${slash}u0001$quote", jsonString("\u0001"))
        assertEquals("$quote$slash${slash}x$quote", jsonString("${slash}x"))
    }

    @Test
    fun tableCellsDoNotBreakOnPipes() {
        val r = exec(doc("large_scale: true", "measures:", "  - a | b"), "draft", "p.yaml")
        assertTrue(r.out.contains("a / b"))
    }

    @Test
    fun readsFilesFromDisk(
        @TempDir dir: Path,
    ) {
        val file = dir.resolve("processing.yaml").toFile()
        file.writeText(doc())
        assertEquals(doc(), readInput(file.path))
        val out = StringBuilder()
        assertEquals(0, Dpia.run(listOf("check", file.path), ::readInput, out, StringBuilder()))
        assertEquals("input_not_found", assertThrows<DpiaException> { readInput(dir.toString()) }.code)
        assertEquals(
            "input_not_found",
            assertThrows<DpiaException> { readInput(dir.resolve("nope.yaml").toString()) }.code,
        )
        val big = dir.resolve("big.yaml").toFile()
        big.writeText("a".repeat(MAX_INPUT_BYTES.toInt() + 1))
        assertEquals("input_too_large", assertThrows<DpiaException> { readInput(big.path) }.code)
    }
}
