package dev.schweppe.terminalcleancopy

import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.ide.CopyPasteManager
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection

/** Cleans whatever text is on the clipboard now - for copies the automatic cleaning did not catch. */
class CleanClipboardAction : AnAction() {
    override fun actionPerformed(event: AnActionEvent) {
        val clipboard = CopyPasteManager.getInstance()
        val text = clipboard.getContents<String>(DataFlavor.stringFlavor) ?: return
        val cleaned = TextCleaner.clean(text, CleanCopySettings.getInstance().options())
        if (cleaned != text) clipboard.setContents(StringSelection(cleaned))
    }

    override fun getActionUpdateThread() = ActionUpdateThread.BGT
}
