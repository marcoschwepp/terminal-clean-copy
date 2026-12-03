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
}
