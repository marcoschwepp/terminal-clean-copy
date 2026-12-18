package dev.schweppe.terminalcleancopy

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.ide.CopyPasteManager
import java.awt.datatransfer.DataFlavor

/** Cleans whatever text is on the clipboard now - for copies the automatic cleaning did not catch. */
class CleanClipboardAction : AnAction() {
    override fun actionPerformed(event: AnActionEvent) {
        val clipboard = CopyPasteManager.getInstance()
        val text = clipboard.getContents<String>(DataFlavor.stringFlavor) ?: return
        val settings = CleanCopySettings.getInstance()
        val cleaned = TextCleaner.clean(text, settings.options())
        // Also when the text is clean already: a Markdown table on the clipboard gets its HTML version this way.
        clipboard.setContents(TerminalClipboardCleaner.clipboardContent(cleaned, settings))
    }

    override fun getActionUpdateThread() = ActionUpdateThread.BGT
}
