package dev.schweppe.terminalcleancopy

import com.intellij.openapi.Disposable
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.wm.ToolWindowManager
import java.awt.KeyboardFocusManager
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import javax.swing.SwingUtilities

/**
 * Rewrites the clipboard right after something was copied from the Terminal tool window, with the cleaned text.
 * Hooks into the IDE clipboard rather than a terminal API, so it works with the classic and the reworked engine -
 * as long as the terminal copies through the IDE's CopyPasteManager (see README: the "Clean Clipboard" action is
 * the fallback when it does not).
 */
@Service(Service.Level.APP)
class TerminalClipboardCleaner : Disposable {
    private var rewriting = false

    init {
        CopyPasteManager.getInstance().addContentChangedListener({ _, newContent -> onCopied(newContent) }, this)
    }

    private fun onCopied(content: Transferable?) {
        val settings = CleanCopySettings.getInstance()
        if (rewriting || content == null || !settings.state.enabled || !copiedFromTerminal()) return
        if (!content.isDataFlavorSupported(DataFlavor.stringFlavor)) return
        val text = runCatching { content.getTransferData(DataFlavor.stringFlavor) as? String }.getOrNull() ?: return
        val cleaned = TextCleaner.clean(text, settings.options())
        if (cleaned == text) return

        rewriting = true
        try {
            CopyPasteManager.getInstance().setContents(StringSelection(cleaned))
            thisLogger().debug("Cleaned terminal copy: ${text.length} -> ${cleaned.length} chars")
        } finally {
            rewriting = false
        }
    }

    /** Whether the keyboard focus sits inside the Terminal tool window of an open project. */
    private fun copiedFromTerminal(): Boolean {
        val focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().focusOwner ?: return false
        return ProjectManager.getInstance().openProjects.any { project ->
            val terminal = ToolWindowManager.getInstance(project).getToolWindow(TERMINAL_TOOL_WINDOW_ID) ?: return@any false
            SwingUtilities.isDescendingFrom(focusOwner, terminal.component)
        }
    }

    override fun dispose() = Unit

    companion object {
        const val TERMINAL_TOOL_WINDOW_ID = "Terminal"
    }
}
