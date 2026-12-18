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
        val convertTables: Boolean = true,
    )

    // Line-leading markers of Claude Code's output (answer bullet, tool result, status) - only at the start of a line.
    private val LEADING_MARKER = Regex("""^(\s*)[⏺⎿●✻]\s?""")
    // A line of a boxed panel: "│ text   │".
    private val BOXED_LINE = Regex("""^(\s*)│\s?(.*?)\s*│\s*$""")
    // A horizontal line of a table drawn with box characters: "┌─────┬─────┐", "├─────┼─────┤", "└─────┴─────┘".
    private val TABLE_BORDER = Regex("""^\s*[┌┬┐├┼┤└┴┘─╭╮╰╯┏┳┓┣╋┫┗┻┛━╔╦╗╠╬╣╚╩╝═╞╪╡╟╫╢]+\s*$""")
    private val TABLE_ROW = Regex("""^\s*[│┃║](.*)[│┃║]\s*$""")
    private val CELL_BORDER = Regex("[│┃║]")
    private const val ROW_SEPARATOR_START = "├┣╠╞╟"
    private val BLOCK_START = Regex("""^\s*([-*•+>#|`]|\d+[.)]\s)""")

    fun clean(text: String, options: Options = Options()): String {
        var lines = text.split('\n').map { it.removeSuffix("\r") }
        if (options.trimTrailingWhitespace) lines = lines.map { it.trimEnd() }
        if (options.stripMarkers) lines = lines.map(::stripLeadingMarker)
        // Before the panel borders go: those are the same characters as the borders of a table row.
        if (options.convertTables) lines = convertTables(lines)
        if (options.stripMarkers) lines = lines.map(::stripPanelBorder)
        if (options.dedent) lines = dedent(lines)
        if (options.unwrap) lines = unwrap(lines)
        if (options.trimTrailingWhitespace) lines = lines.dropLastWhile { it.isBlank() }
        return lines.joinToString("\n")
    }

    private fun stripPanelBorder(line: String): String =
        BOXED_LINE.matchEntire(line)?.let { it.groupValues[1] + it.groupValues[2] } ?: line

    private fun stripLeadingMarker(line: String): String {
        // Replaced by spaces, not removed: the following lines are indented to align with the text after the marker.
        val marker = LEADING_MARKER.find(line) ?: return line
        val indent = marker.groupValues[1]
        return indent + " ".repeat(marker.value.length - indent.length) + line.substring(marker.range.last + 1)
    }

    /** Replaces every table drawn with box characters by a Markdown table; everything else stays as it is. */
    private fun convertTables(lines: List<String>): List<String> {
        val result = mutableListOf<String>()
        var index = 0
        while (index < lines.size) {
            var end = index
            while (end < lines.size && (TABLE_BORDER.matches(lines[end]) || TABLE_ROW.matches(lines[end]))) end++
            if (end == index) {
                result += lines[index++]
                continue
            }
            val block = lines.subList(index, end)
            result += markdownTable(block) ?: block
            index = end
        }
        return result
    }

    /** The Markdown table for a block of border and row lines, or null when the block is no table (e.g. a panel). */
    private fun markdownTable(block: List<String>): List<String>? {
        val separators = block.count { TABLE_BORDER.matches(it) && it.trimStart().first() in ROW_SEPARATOR_START }
        // A line between all rows (Claude Code): the lines between two of them are one row whose cells were wrapped.
        // With a line under the header only, that can not be told from several rows, so each line is a row then.
        val linesBetweenRows = separators >= 2
        val rows = mutableListOf<List<String>>()
        var pending = mutableListOf<List<String>>()
        var separatorsSeen = 0
        fun flush(asOneRow: Boolean) {
            if (pending.isEmpty()) return
            if (asOneRow) {
                rows += pending.first().indices.map { column -> pending.map { it[column] }.filter(String::isNotEmpty).joinToString(" ") }
            } else {
                rows += pending
            }
            pending = mutableListOf()
        }
        for (line in block) {
            val row = TABLE_ROW.matchEntire(line)
            if (row != null) {
                pending += row.groupValues[1].split(CELL_BORDER).map { it.trim() }
            } else {
                val isSeparator = line.trimStart().first() in ROW_SEPARATOR_START
                if (isSeparator) separatorsSeen++
                // The lines above the first separator are the header, also when it is the only separator.
                flush(asOneRow = linesBetweenRows || (isSeparator && separatorsSeen == 1))
            }
        }
        flush(asOneRow = linesBetweenRows)

        val columns = rows.firstOrNull()?.size ?: return null
        if (columns < 2 || rows.any { it.size != columns }) return null
        if (rows.size < 2 && block.none { TABLE_BORDER.matches(it) }) return null

        val indent = " ".repeat(block.minOf { line -> line.takeWhile { it == ' ' }.length })
        val cells = rows.map { row -> row.map { it.replace("|", "\\|") } }
        val widths = (0 until columns).map { column -> maxOf(3, cells.maxOf { it[column].length }) }
        fun line(values: List<String>) = indent + "| " + values.mapIndexed { column, value -> value.padEnd(widths[column]) }.joinToString(" | ") + " |"
        return listOf(line(cells.first()), line(widths.map { "-".repeat(it) })) + cells.drop(1).map(::line)
    }

    private val MARKDOWN_ROW = Regex("""^\s*\|.*\|$""")
    private val MARKDOWN_DELIMITER = Regex("""^\s*\|(\s*:?-+:?\s*\|)+$""")
    private val UNESCAPED_PIPE = Regex("""(?<!\\)\|""")

    /**
     * The text as HTML with its Markdown tables as HTML tables, for programs that paste rich text (Teams, Outlook,
     * Word): they show a Markdown table as plain characters. Null when the text has no table.
     */
    fun htmlWithTables(text: String): String? {
        val lines = text.split('\n')
        val html = StringBuilder()
        val paragraph = mutableListOf<String>()
        fun flushParagraph() {
            if (paragraph.isNotEmpty()) html.append("<p>").append(paragraph.joinToString("<br>") { escapeHtml(it, keepIndent = true) }).append("</p>")
            paragraph.clear()
        }
        var tables = 0
        var index = 0
        while (index < lines.size) {
            val isTable = index + 1 < lines.size && MARKDOWN_ROW.matches(lines[index]) && MARKDOWN_DELIMITER.matches(lines[index + 1])
            if (!isTable) {
                if (lines[index].isBlank()) flushParagraph() else paragraph += lines[index]
                index++
                continue
            }
            flushParagraph()
            var end = index + 2
            while (end < lines.size && MARKDOWN_ROW.matches(lines[end])) end++
            html.append("<table border=\"1\" cellspacing=\"0\" cellpadding=\"4\" style=\"border-collapse:collapse\">")
            html.append(htmlRow(lines[index], "th"))
            for (row in index + 2 until end) html.append(htmlRow(lines[row], "td"))
            html.append("</table>")
            tables++
            index = end
        }
        flushParagraph()
        return if (tables == 0) null else html.toString()
    }

    private fun htmlRow(line: String, tag: String): String {
        val cells = line.trim().removePrefix("|").removeSuffix("|").split(UNESCAPED_PIPE)
        return cells.joinToString("", "<tr>", "</tr>") { "<$tag align=\"left\">${escapeHtml(it.trim().replace("\\|", "|"), keepIndent = false)}</$tag>" }
    }

    private fun escapeHtml(text: String, keepIndent: Boolean): String {
        val escaped = text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        if (!keepIndent) return escaped
        val indent = escaped.takeWhile { it == ' ' }.length
        return "&nbsp;".repeat(indent) + escaped.drop(indent)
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
                !BLOCK_START.containsMatchIn(line) && !line.startsWith(" ") && !previous.startsWith("|")
            if (continues) result[result.lastIndex] = previous.trimEnd() + " " + line.trim() else result += line
        }
        return result
    }
}
