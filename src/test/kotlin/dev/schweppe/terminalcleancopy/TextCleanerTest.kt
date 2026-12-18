package dev.schweppe.terminalcleancopy

import kotlin.test.Test
import kotlin.test.assertEquals

class TextCleanerTest {
    @Test
    fun `removes the padding up to the window width`() {
        assertEquals("Kurze Zeile\nNoch eine", TextCleaner.clean("Kurze Zeile                    \nNoch eine          \n   \n"))
    }

    @Test
    fun `removes markers and the indentation of claude code output`() {
        val copied = "⏺ Der Fix ist drin.          \n  Zweite Zeile der Antwort.   \n\n  - Punkt eins                 "
        assertEquals("Der Fix ist drin.\nZweite Zeile der Antwort.\n\n- Punkt eins", TextCleaner.clean(copied))
    }

    @Test
    fun `strips panel borders`() {
        assertEquals("Titel\nInhalt", TextCleaner.clean("│ Titel      │\n│ Inhalt     │"))
    }

    @Test
    fun `keeps relative indentation of code`() {
        val copied = "    if (x) {      \n        y()    \n    }"
        assertEquals("if (x) {\n    y()\n}", TextCleaner.clean(copied))
    }

    @Test
    fun `joins wrapped lines only when asked`() {
        val copied = "Das ist ein langer Satz, den das Terminal an der Fensterbreite\numgebrochen hat.\n\n- Liste bleibt\n- wie sie ist"
        val options = TextCleaner.Options(unwrap = true)
        assertEquals("Das ist ein langer Satz, den das Terminal an der Fensterbreite umgebrochen hat.\n\n- Liste bleibt\n- wie sie ist", TextCleaner.clean(copied, options))
        assertEquals(copied, TextCleaner.clean(copied))
    }

    @Test
    fun `leaves markers inside a line alone`() {
        assertEquals("Status: ⏺ läuft", TextCleaner.clean("Status: ⏺ läuft"))
    }

    @Test
    fun `converts a table into a markdown table`() {
        val copied = """
            ⏺ Die Werte:

              ┌──────────┬───────┐
              │ Name     │ Wert  │
              ├──────────┼───────┤
              │ Paletten │ 12    │
              ├──────────┼───────┤
              │ Gewicht  │ 480kg │
              └──────────┴───────┘

              Fertig.
        """.trimIndent()
        val expected = """
            Die Werte:

            | Name     | Wert  |
            | -------- | ----- |
            | Paletten | 12    |
            | Gewicht  | 480kg |

            Fertig.
        """.trimIndent()
        assertEquals(expected, TextCleaner.clean(copied))
    }

    @Test
    fun `joins the wrapped cells of a table row`() {
        val copied = """
            ┌────────┬──────────────┐
            │ Option │ Beschreibung │
            ├────────┼──────────────┤
            │ dedent │ Entfernt die │
            │        │ Einrückung   │
            ├────────┼──────────────┤
            │ a|b    │ kurz         │
            └────────┴──────────────┘
        """.trimIndent()
        val expected = """
            | Option | Beschreibung            |
            | ------ | ----------------------- |
            | dedent | Entfernt die Einrückung |
            | a\|b   | kurz                    |
        """.trimIndent()
        assertEquals(expected, TextCleaner.clean(copied))
    }

    @Test
    fun `keeps the rows of a table that only has a line under its header`() {
        val copied = "┌────┬────┐\n│ id │ ok │\n├────┼────┤\n│ 1  │ ja │\n│ 2  │    │\n└────┴────┘"
        assertEquals("| id  | ok  |\n| --- | --- |\n| 1   | ja  |\n| 2   |     |", TextCleaner.clean(copied))
    }

    @Test
    fun `leaves tables alone when the conversion is off and panels in any case`() {
        val table = "┌───┬───┐\n│ a │ b │\n└───┴───┘"
        assertEquals(table, TextCleaner.clean(table, TextCleaner.Options(convertTables = false, stripMarkers = false)))
        assertEquals("╭───────╮\nTitel\n╰───────╯", TextCleaner.clean("╭───────╮\n│ Titel │\n╰───────╯"))
    }

    @Test
    fun `offers tables as html for rich text editors`() {
        val cleaned = TextCleaner.clean("Werte <neu>:\n\n┌─────┬────┐\n│ id  │ ok │\n├─────┼────┤\n│ a|b │ ja │\n└─────┴────┘\n\nEnde")
        val table = "<table border=\"1\" cellspacing=\"0\" cellpadding=\"4\" style=\"border-collapse:collapse\">" +
            "<tr><th align=\"left\">id</th><th align=\"left\">ok</th></tr>" +
            "<tr><td align=\"left\">a|b</td><td align=\"left\">ja</td></tr></table>"
        assertEquals("<p>Werte &lt;neu&gt;:</p>$table<p>Ende</p>", TextCleaner.htmlWithTables(cleaned))
        assertEquals(null, TextCleaner.htmlWithTables("Kein | Tabellen | Text"))
    }
}
