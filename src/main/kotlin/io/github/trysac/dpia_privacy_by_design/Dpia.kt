package io.github.trysac.dpia_privacy_by_design

private const val EXIT_OK = 0
private const val EXIT_FINDINGS = 1
private const val EXIT_USAGE = 2
private val COMMANDS = setOf("check", "draft", "rules")
private val REGIMES = setOf("gdpr", "pe29733", "both")
private val FORMATS = setOf("json", "md")
private const val USAGE = "usage: dpia check|draft <processing.yaml> [--regime R] [--format F] | dpia rules"

internal class Options(
    val command: String,
    val file: String,
    val regime: String,
    val format: String,
)

private fun usageError(message: String): Nothing = fail("usage", message)

internal fun parseArgs(args: List<String>): Options {
    val command = args.firstOrNull() ?: usageError("missing command")
    if (command !in COMMANDS) usageError("unknown command")
    var regime = "both"
    var format = "md"
    val positional = mutableListOf<String>()
    var i = 1
    while (i < args.size) {
        val arg = args[i]
        if (arg == "--regime" || arg == "--format") {
            val value = args.getOrNull(i + 1) ?: usageError("missing value for $arg")
            if (arg == "--regime") {
                regime = value
            } else {
                format = value
            }
            i += 2
        } else if (arg.startsWith("--")) {
            usageError("unknown option")
        } else {
            positional += arg
            i++
        }
    }
    if (regime !in REGIMES) usageError("regime must be gdpr, pe29733 or both")
    if (format !in FORMATS) usageError("format must be json or md")
    val expected = if (command == "rules") 0 else 1
    if (positional.size != expected) usageError("unexpected number of file arguments")
    return Options(command, positional.firstOrNull() ?: "", regime, format)
}

private fun execute(
    args: List<String>,
    readFile: (String) -> String,
    out: Appendable,
): Int {
    val o = parseArgs(args)
    if (o.command == "rules") {
        out.append(renderRules(o.format))
        return EXIT_OK
    }
    val a = assess(parseProcessing(readFile(o.file)))
    out.append(if (o.command == "check") renderCheck(a, o.format) else renderDraft(a, o.regime, o.format))
    return if (a.findings.isEmpty()) EXIT_OK else EXIT_FINDINGS
}

/** Entry point of the `dpia` command line tool. */
public object Dpia {
    /**
     * Runs the CLI with [args], reading input files through [readFile] and writing to [out] and [err].
     * Returns the exit code: 0 without findings, 1 with findings, 2 on a usage or input error.
     */
    public fun run(
        args: List<String>,
        readFile: (String) -> String,
        out: Appendable,
        err: Appendable,
    ): Int {
        try {
            return execute(args, readFile, out)
        } catch (e: DpiaException) {
            err.appendLine("error[${e.code}]: ${e.message}")
            err.appendLine(USAGE)
            return EXIT_USAGE
        }
    }
}
