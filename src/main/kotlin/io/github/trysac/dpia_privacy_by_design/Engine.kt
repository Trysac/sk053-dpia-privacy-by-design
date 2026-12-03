package io.github.trysac.dpia_privacy_by_design

internal const val RULES_VERIFIED = "2026-12-03"
internal const val NOTICE = "Not legal advice."
private const val LEVEL_MEDIUM = 2
private const val LEVEL_HIGH = 3
private const val LOW_MAX = 3
private const val MEDIUM_MAX = 6

internal data class Rule(
    val id: String,
    val title: String,
)

internal data class Finding(
    val rule: String,
    val message: String,
)

internal val RULES: List<Rule> =
    listOf(
        Rule("SK053-R01", "processing purpose is missing"),
        Rule("SK053-R02", "no lawful basis stated"),
        Rule("SK053-R03", "special category data without a safeguard"),
        Rule("SK053-R04", "international transfer without a mechanism"),
        Rule("SK053-R05", "retention without a period"),
        Rule("SK053-R06", "automated decision without human review"),
        Rule("SK053-R07", "high risk without a measure"),
    )

private val RISK_IDS =
    setOf("special_category", "automated_decision", "large_scale", "vulnerable_subjects", "international_transfer")
private val SPECIAL_WORDS =
    listOf(
        "health",
        "biometric",
        "genetic",
        "religio",
        "politic",
        "ethnic",
        "racial",
        "trade union",
        "sexual",
        "criminal",
    )
private val VULNERABLE_WORDS = listOf("child", "minor", "vulnerable")

/** A risk with likelihood and impact on a 1..3 scale and its assigned measures. */
internal data class Risk(
    val id: String,
    val title: String,
    val likelihood: Int,
    val impact: Int,
    val measures: List<String>,
) {
    val residualLikelihood: Int
        get() = if (measures.isEmpty()) likelihood else maxOf(1, likelihood - 1)
    val inherentScore: Int
        get() = likelihood * impact
    val residualScore: Int
        get() = residualLikelihood * impact
}

internal fun levelOf(score: Int): String =
    when {
        score <= LOW_MAX -> "low"
        score <= MEDIUM_MAX -> "medium"
        else -> "high"
    }

/** The result of assessing one processing description. */
internal class Assessment(
    val processing: Processing,
    val findings: List<Finding>,
    val risks: List<Risk>,
) {
    val needsDpia: Boolean
        get() = risks.isNotEmpty()
    val residual: String
        get() = levelOf(risks.maxOfOrNull { it.residualScore } ?: 0)
}

private fun mentions(
    items: List<String>,
    words: List<String>,
): Boolean = items.any { item -> words.any { item.lowercase().contains(it) } }

private fun hasSpecial(p: Processing): Boolean = mentions(p.list("data") + p.list("special_categories"), SPECIAL_WORDS)

private fun triggers(p: Processing): List<Risk> {
    val out = mutableListOf<Risk>()
    if (hasSpecial(p)) {
        out +=
            Risk("special_category", "special category data exposed or misused", LEVEL_HIGH, LEVEL_HIGH, emptyList())
    }
    if (p.flag("automated_decision")) {
        out +=
            Risk("automated_decision", "unfair automated decision", LEVEL_MEDIUM, LEVEL_HIGH, emptyList())
    }
    if (p.flag("large_scale")) {
        out +=
            Risk("large_scale", "large scale processing", LEVEL_MEDIUM, LEVEL_MEDIUM, emptyList())
    }
    if (mentions(p.list("subjects"), VULNERABLE_WORDS)) {
        out += Risk("vulnerable_subjects", "data of vulnerable subjects", LEVEL_MEDIUM, LEVEL_HIGH, emptyList())
    }
    if (p.list("transfers").isNotEmpty()) {
        out += Risk("international_transfer", "loss of protection abroad", LEVEL_MEDIUM, LEVEL_MEDIUM, emptyList())
    }
    return out
}

private fun parseMeasures(p: Processing): List<Pair<String?, String>> {
    val out = mutableListOf<Pair<String?, String>>()
    for (item in p.list("measures")) {
        val key = item.substringBefore(':', "").trim()
        if (key in RISK_IDS) {
            out += Pair<String?, String>(key, item.substringAfter(':').trim())
        } else {
            out += Pair<String?, String>(null, item)
        }
    }
    return out
}

private fun attach(
    risk: Risk,
    measures: List<Pair<String?, String>>,
): Risk {
    val own = measures.filter { it.first == null || it.first == risk.id }
    return risk.copy(measures = own.map { it.second })
}

private fun findingsFor(
    p: Processing,
    risks: List<Risk>,
): List<Finding> {
    val out = mutableListOf<Finding>()
    if (!p.has("purpose")) out += Finding("SK053-R01", "processing purpose is missing")
    if (!p.has("lawful_basis")) out += Finding("SK053-R02", "no lawful basis stated")
    if (hasSpecial(p) && !p.has("safeguards")) out += Finding("SK053-R03", "special category data without a safeguard")
    if (p.list("transfers").isNotEmpty() && !p.has("transfer_mechanism")) {
        out += Finding("SK053-R04", "international transfer without a mechanism")
    }
    if (!p.has("retention")) out += Finding("SK053-R05", "retention without a period")
    if (p.flag("automated_decision") && !p.flag("human_review")) {
        out += Finding("SK053-R06", "automated decision without human review")
    }
    for (risk in risks.filter { it.measures.isEmpty() && levelOf(it.inherentScore) == "high" }) {
        out += Finding("SK053-R07", "high risk without a measure: ${risk.id}")
    }
    return out
}

/** Applies every rule to [p]. */
internal fun assess(p: Processing): Assessment {
    val measures = parseMeasures(p)
    val risks = triggers(p).map { attach(it, measures) }
    return Assessment(p, findingsFor(p, risks), risks)
}
