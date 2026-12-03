package io.github.trysac.dpia_privacy_by_design

internal const val MAX_INPUT_CHARS = 100_000
internal const val MAX_LINES = 2_000
private val TRUE_VALUES = setOf("true", "yes")

/** A parsed processing description: keys mapped to scalar or list values. */
internal class Processing(
    private val fields: Map<String, List<String>>,
) {
    fun list(key: String): List<String> = fields[key].orEmpty()

    fun text(key: String): String? = list(key).firstOrNull { it.isNotBlank() }

    fun has(key: String): Boolean = text(key) != null

    fun flag(key: String): Boolean = (text(key)?.lowercase() ?: "") in TRUE_VALUES
}

/** Parses the supported YAML subset: `key: value`, `key: [a, b]` and `- item` lists. */
internal fun parseProcessing(text: String): Processing {
    if (text.length > MAX_INPUT_CHARS) fail("input_too_large", "processing description is too large")
    val lines = text.lines()
    if (lines.size > MAX_LINES) fail("input_too_large", "processing description has too many lines")
    val fields = LinkedHashMap<String, MutableList<String>>()
    var current: MutableList<String>? = null
    for (raw in lines) {
        val line = raw.trimEnd()
        if (line.isBlank() || line.trimStart().startsWith("#")) continue
        val indented = line.first().isWhitespace() || line.startsWith("-")
        current = if (indented) addItem(current, line) else startKey(fields, line)
    }
    if (fields.isEmpty()) fail("empty_document", "processing description is empty")
    return Processing(fields)
}

private fun addItem(
    current: MutableList<String>?,
    line: String,
): MutableList<String> {
    val item = line.trim()
    if (current == null || !item.startsWith("-")) fail("invalid_yaml", "list item outside a key")
    val value = unquote(item.removePrefix("-").trim())
    if (value.isNotBlank()) current.add(value)
    return current
}

private fun startKey(
    fields: MutableMap<String, MutableList<String>>,
    line: String,
): MutableList<String> {
    val idx = line.indexOf(':')
    if (idx <= 0) fail("invalid_yaml", "line is not a key or a list item")
    val key = line.substring(0, idx).trim()
    val value = line.substring(idx + 1).trim()
    val list = fields.getOrPut(key) { mutableListOf() }
    if (value.startsWith("[") && value.endsWith("]")) {
        for (part in value.substring(1, value.length - 1).split(',')) {
            val item = unquote(part.trim())
            if (item.isNotBlank()) list.add(item)
        }
    } else if (value.isNotBlank()) {
        list.add(unquote(value))
    }
    return list
}

private fun unquote(value: String): String {
    val first = value.firstOrNull()
    val quoted = value.length >= 2 && (first == '"' || first == '\'') && value.last() == first
    return if (quoted) value.substring(1, value.length - 1) else value
}
