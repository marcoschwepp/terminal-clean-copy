package dev.schweppe.terminalcleancopy

/**
 * Cleans text copied from a terminal that runs a TUI like Claude Code. Such apps pad every line with spaces up to
 * the window width, indent their output and prefix it with markers (⏺, ⎿), so a plain copy brings all of that along.
 */
object TextCleaner {
    data class Options(
        val trimTrailingWhitespace: Boolean = true,
        val stripMarkers: Boolean = true,
        val dedent: Boolean = true,
        val unwrap: Boolean = false,
    )

    // Line-leading markers of Claude Code's output (answer bullet, tool result, status) - only at the start of a line.
    private val LEADING_MARKER = Regex("""^(\s*)[⏺⎿●✻]\s?""")
    // A line of a boxed panel: "│ text   │".
    private val BOXED_LINE = Regex("""^(\s*)│\s?(.*?)\s*│\s*$""")
    private val BLOCK_START = Regex("""^\s*([-*•+>#|`]|\d+[.)]\s)""")

    fun clean(text: String, options: Options = Options()): String {
        var lines = text.split('\n').map { it.removeSuffix("\r") }
        if (options.trimTrailingWhitespace) lines = lines.map { it.trimEnd() }
        if (options.stripMarkers) lines = lines.map(::stripMarker)
        if (options.dedent) lines = dedent(lines)
        if (options.unwrap) lines = unwrap(lines)
        if (options.trimTrailingWhitespace) lines = lines.dropLastWhile { it.isBlank() }
        return lines.joinToString("\n")
    }

    private fun stripMarker(line: String): String {
        BOXED_LINE.matchEntire(line)?.let { return it.groupValues[1] + it.groupValues[2] }
        // Replaced by spaces, not removed: the following lines are indented to align with the text after the marker.
        val marker = LEADING_MARKER.find(line) ?: return line
        val indent = marker.groupValues[1]
        return indent + " ".repeat(marker.value.length - indent.length) + line.substring(marker.range.last + 1)
    }

    /** Removes the indentation all non-blank lines share. */
    private fun dedent(lines: List<String>): List<String> {
        val indent = lines.filter { it.isNotBlank() }.minOfOrNull { line -> line.takeWhile { it == ' ' || it == '\t' }.length } ?: 0
        return if (indent == 0) lines else lines.map { if (it.isBlank()) it.trim() else it.drop(indent) }
    }

    /**
     * Joins lines the terminal wrapped back into paragraphs: a line continues the previous one when that one is long
     * (it ran to the wrap width), is no heading and the line itself does not start a list item, quote, table or code.
     */
    private fun unwrap(lines: List<String>): List<String> {
        val wrapWidth = lines.maxOfOrNull { it.length } ?: return lines
        val result = mutableListOf<String>()
        for (line in lines) {
            val previous = result.lastOrNull()
            val continues = previous != null && previous.isNotBlank() && line.isNotBlank() &&
                previous.length >= wrapWidth * 0.6 && !previous.trimEnd().endsWith(":") &&
                !BLOCK_START.containsMatchIn(line) && !line.startsWith(" ")
            if (continues) result[result.lastIndex] = previous.trimEnd() + " " + line.trim() else result += line
        }
        return result
    }
}
