package io.github.trysac.dpia_privacy_by_design

import java.io.File
import kotlin.system.exitProcess

internal const val MAX_INPUT_BYTES = 400_000L

internal fun readInput(path: String): String {
    val file = File(path)
    if (!file.isFile) fail("input_not_found", "input file not found")
    if (file.length() > MAX_INPUT_BYTES) fail("input_too_large", "input file is too large")
    return runCatching { file.readText() }.getOrNull() ?: fail("io_error", "cannot read input file")
}

/** Command line entry point of the `dpia` tool; exits with 0, 1 or 2. */
public fun main(args: Array<String>) {
    val out = StringBuilder()
    val err = StringBuilder()
    val code = Dpia.run(args.toList(), ::readInput, out, err)
    System.out.write(out.toString().toByteArray(Charsets.UTF_8))
    System.out.flush()
    System.err.write(err.toString().toByteArray(Charsets.UTF_8))
    System.err.flush()
    exitProcess(code)
}
