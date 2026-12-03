package io.github.trysac.dpia_privacy_by_design

private const val HEX_RADIX = 16
private const val HEX_WIDTH = 4
private const val MISSING = "(missing)"
private const val NONE_STATED = "(none stated)"
private const val NO_RISKS = "No risk trigger was found in the description; these rules do not indicate a full DPIA."

internal fun jsonString(value: String): String {
    val sb = StringBuilder().append('"')
    for (c in value) {
        when {
            c == '"' || c == '\\' -> sb.append('\\').append(c)
            c < ' ' -> sb.append("\\u").append(c.code.toString(HEX_RADIX).padStart(HEX_WIDTH, '0'))
            else -> sb.append(c)
        }
    }
    return sb.append('"').toString()
}

private fun q(value: String?): String = if (value == null) "null" else jsonString(value)

private fun arr(items: List<String>): String = items.joinToString(",", "[", "]")

private fun strings(items: List<String>): String = arr(items.map { jsonString(it) })

private fun obj(pairs: List<Pair<String, String>>): String {
    val parts = pairs.map { jsonString(it.first) + ":" + it.second }
    return parts.joinToString(",", "{", "}")
}

private fun decision(a: Assessment): String =
    if (a.needsDpia) "yes (" + a.risks.joinToString(", ") { it.id } + ")" else "no"

internal object JsonOut {
    private fun findingsJson(a: Assessment): String {
        val items = a.findings.map { obj(listOf("rule" to q(it.rule), "message" to q(it.message))) }
        return arr(items)
    }

    private fun riskJson(r: Risk): String {
        val fields = mutableListOf<Pair<String, String>>()
        fields += "id" to q(r.id)
        fields += "title" to q(r.title)
        fields += "likelihood" to r.likelihood.toString()
        fields += "impact" to r.impact.toString()
        fields += "inherent_level" to q(levelOf(r.inherentScore))
        fields += "mitigated" to r.measures.isNotEmpty().toString()
        fields += "residual_level" to q(levelOf(r.residualScore))
        return obj(fields)
    }

    private fun measuresJson(a: Assessment): String {
        val owner = a.processing.text("owner") ?: "unassigned"
        val items = mutableListOf<String>()
        for (r in a.risks) {
            for (m in r.measures) {
                items += obj(listOf("risk" to q(r.id), "measure" to q(m), "owner" to q(owner)))
            }
        }
        return arr(items)
    }

    fun checkJson(a: Assessment): String {
        val fields = mutableListOf<Pair<String, String>>()
        fields += "command" to q("check")
        fields += "needs_dpia" to a.needsDpia.toString()
        fields += "findings" to findingsJson(a)
        fields += "rules_verified" to q(RULES_VERIFIED)
        fields += "notice" to q(NOTICE)
        return obj(fields) + "\n"
    }

    fun draftJson(
        a: Assessment,
        regime: String,
    ): String {
        val p = a.processing
        val fields = mutableListOf<Pair<String, String>>()
        fields += "command" to q("draft")
        fields += "regime" to q(regime)
        fields += "needs_dpia" to a.needsDpia.toString()
        fields += "purpose" to q(p.text("purpose"))
        fields += "lawful_basis" to q(p.text("lawful_basis"))
        fields += "data" to strings(p.list("data"))
        fields += "subjects" to strings(p.list("subjects"))
        fields += "recipients" to strings(p.list("recipients"))
        fields += "retention" to q(p.text("retention"))
        fields += "risks" to arr(a.risks.map { riskJson(it) })
        fields += "measures" to measuresJson(a)
        fields += "residual" to q(a.residual)
        fields += "findings" to findingsJson(a)
        fields += "rules_verified" to q(RULES_VERIFIED)
        fields += "notice" to q(NOTICE)
        return obj(fields) + "\n"
    }
}

internal object MdOut {
    fun findingLines(a: Assessment): List<String> =
        if (a.findings.isEmpty()) listOf("No findings.") else a.findings.map { "- ${it.rule}: ${it.message}" }

    fun checkMd(a: Assessment): String {
        val sb = StringBuilder()
        sb.appendLine("# DPIA check")
        sb.appendLine()
        sb.appendLine("> $NOTICE Regulation rules last verified on $RULES_VERIFIED.")
        sb.appendLine()
        sb.appendLine("DPIA required: ${decision(a)}")
        sb.appendLine()
        sb.appendLine("## Findings")
        sb.appendLine()
        findingLines(a).forEach { sb.appendLine(it) }
        return sb.toString()
    }

    fun section(
        title: String,
        lines: List<String>,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("## $title")
        sb.appendLine()
        lines.forEach { sb.appendLine(it) }
        sb.appendLine()
        return sb.toString()
    }

    private fun regimeLines(regime: String): List<String> {
        val gdpr =
            listOf(
                "GDPR (Regulation (EU) 2016/679), Article 35: data protection impact assessment",
                "GDPR Articles 6, 9, 22 and 44-49: lawful basis, special categories, automated decisions, transfers",
            )
        val peru = listOf("Peru Law 29733 (Personal Data Protection Law) and its implementing regulation")
        return when (regime) {
            "gdpr" -> gdpr
            "pe29733" -> peru
            else -> gdpr + peru
        }
    }

    private fun listOrNone(items: List<String>): String = if (items.isEmpty()) NONE_STATED else items.joinToString(", ")

    fun descriptionMd(
        a: Assessment,
        regime: String,
    ): String {
        val p = a.processing
        val sb = StringBuilder()
        sb.append(section("1. Legal framework", regimeLines(regime).map { "- $it" }))
        sb.append(section("2. Purpose", listOf(p.text("purpose") ?: MISSING)))
        sb.append(section("3. Lawful basis", listOf(p.text("lawful_basis") ?: MISSING)))
        val dataLines =
            listOf(
                "Data: ${listOrNone(p.list("data"))}",
                "Data subjects: ${listOrNone(p.list("subjects"))}",
                "Recipients: ${listOrNone(p.list("recipients"))}",
            )
        sb.append(section("4. Data and data subjects", dataLines))
        val retentionLines =
            listOf(
                "Retention: ${p.text("retention") ?: MISSING}",
                "Transfers: ${listOrNone(p.list("transfers"))}",
                "Transfer mechanism: ${p.text("transfer_mechanism") ?: NONE_STATED}",
            )
        sb.append(section("5. Retention and transfers", retentionLines))
        return sb.toString()
    }
}

internal object MdRisk {
    private fun cell(value: String): String = value.replace("|", "/")

    private fun rowOf(r: Risk): String {
        val measures = if (r.measures.isEmpty()) "UNMITIGATED" else r.measures.joinToString("; ") { cell(it) }
        val parts =
            listOf(
                r.id,
                cell(r.title),
                r.likelihood.toString(),
                r.impact.toString(),
                levelOf(r.inherentScore),
                measures,
                levelOf(r.residualScore),
            )
        return parts.joinToString(" | ", "| ", " |")
    }

    private fun tableLines(a: Assessment): List<String> {
        val lines =
            mutableListOf(
                "| ID | Risk | Likelihood | Impact | Inherent | Measures | Residual |",
                "|---|---|---|---|---|---|---|",
            )
        for (r in a.risks) lines += rowOf(r)
        return lines
    }

    private fun measureLines(a: Assessment): List<String> {
        val owner = a.processing.text("owner") ?: "unassigned"
        val lines = mutableListOf<String>()
        for (r in a.risks) {
            if (r.measures.isEmpty()) lines += "- ${r.id}: NO MEASURE - assign a measure and an owner"
            for (m in r.measures) lines += "- ${r.id} (owner: $owner): $m"
        }
        return if (lines.isEmpty()) listOf("No risks to treat.") else lines
    }

    private fun risksMd(a: Assessment): String {
        val sb = StringBuilder()
        sb.append(MdOut.section("6. Risks", if (a.risks.isEmpty()) listOf(NO_RISKS) else tableLines(a)))
        sb.append(MdOut.section("7. Measures and owners", measureLines(a)))
        val residual =
            listOf(
                "Overall residual risk: ${a.residual}",
                "A high residual risk may call for prior consultation with the authority; " +
                    "that step is outside this tool.",
            )
        sb.append(MdOut.section("8. Residual risk", residual))
        sb.append(MdOut.section("9. Findings", MdOut.findingLines(a)))
        return sb.toString()
    }

    fun draftMd(
        a: Assessment,
        regime: String,
    ): String {
        val sb = StringBuilder()
        sb.appendLine("# Data protection impact assessment (draft)")
        sb.appendLine()
        sb.appendLine("> $NOTICE Regulation rules last verified on $RULES_VERIFIED.")
        sb.appendLine()
        sb.appendLine("Regime: $regime")
        sb.appendLine("DPIA required: ${decision(a)}")
        sb.appendLine()
        sb.append(MdOut.descriptionMd(a, regime))
        sb.append(risksMd(a))
        sb.appendLine("---")
        sb.appendLine(
            "$NOTICE Rules verified on $RULES_VERIFIED. This draft needs human review; " +
                "it is not a certification or a conformity statement.",
        )
        return sb.toString()
    }
}

internal fun renderCheck(
    a: Assessment,
    format: String,
): String = if (format == "json") JsonOut.checkJson(a) else MdOut.checkMd(a)

internal fun renderDraft(
    a: Assessment,
    regime: String,
    format: String,
): String = if (format == "json") JsonOut.draftJson(a, regime) else MdRisk.draftMd(a, regime)

internal fun renderRules(format: String): String {
    if (format == "json") {
        val rules = RULES.map { obj(listOf("id" to q(it.id), "title" to q(it.title))) }
        val fields = mutableListOf<Pair<String, String>>()
        fields += "rules" to arr(rules)
        fields += "rules_verified" to q(RULES_VERIFIED)
        fields += "notice" to q(NOTICE)
        return obj(fields) + "\n"
    }
    val sb = StringBuilder()
    sb.appendLine("# DPIA rules")
    sb.appendLine()
    sb.appendLine("> $NOTICE Regulation rules last verified on $RULES_VERIFIED.")
    sb.appendLine()
    RULES.forEach { sb.appendLine("- ${it.id}: ${it.title}") }
    return sb.toString()
}
