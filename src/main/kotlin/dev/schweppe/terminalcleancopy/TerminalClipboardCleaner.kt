package dev.schweppe.terminalcleancopy

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.components.Service
import com.intellij.openapi.diagnostic.thisLogger
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.ProjectManager
import com.intellij.openapi.util.SystemInfo
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.ui.mac.foundation.Foundation
import com.intellij.util.concurrency.AppExecutorUtil
import com.intellij.util.ui.TextTransferable
import java.awt.KeyboardFocusManager
import java.awt.datatransfer.DataFlavor
import java.awt.datatransfer.StringSelection
import java.awt.datatransfer.Transferable
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities

/**
 * Rewrites the clipboard right after something was copied from the Terminal tool window, with the cleaned text.
 * Hooks into the IDE clipboard rather than a terminal API, so it works with the classic and the reworked engine.
 *
 * A program that handles the mouse itself copies without the IDE: Claude Code in fullscreen mode selects and copies
 * on its own, straight to the system clipboard. No listener reports that, so on macOS the change counter of the
 * pasteboard is watched as well.
 */
@Service(Service.Level.APP)
class TerminalClipboardCleaner : Disposable {
    private var rewriting = false
    private var pasteboardChangeCount = -1L
    private val pasteboardWatcher: ScheduledFuture<*>?

    init {
        CopyPasteManager.getInstance().addContentChangedListener({ _, newContent -> onCopied(newContent) }, this)
        // Off the UI thread and without AWT: reading the clipboard there on a timer blocks typing in the terminal.
        pasteboardWatcher = if (SystemInfo.isMac) {
            AppExecutorUtil.getAppScheduledExecutorService()
                .scheduleWithFixedDelay(::watchPasteboard, WATCH_INTERVAL_MS, WATCH_INTERVAL_MS, TimeUnit.MILLISECONDS)
        } else {
            null
        }
    }

    private fun onCopied(content: Transferable?) {
        if (rewriting || content == null || !content.isDataFlavorSupported(DataFlavor.stringFlavor)) return
        val text = runCatching { content.getTransferData(DataFlavor.stringFlavor) as? String }.getOrNull() ?: return
        cleanCopied(text, "IDE clipboard")
    }

    /** Runs on a pooled thread: hands text over that reached the macOS pasteboard since the last look. */
    private fun watchPasteboard() {
        try {
            val pool = Foundation.NSAutoreleasePool()
            val text = try {
                val pasteboard = Foundation.invoke("NSPasteboard", "generalPasteboard")
                val changeCount = Foundation.invoke(pasteboard, "changeCount").toLong()
                val changed = pasteboardChangeCount != -1L && changeCount != pasteboardChangeCount
                pasteboardChangeCount = changeCount
                if (!changed || !CleanCopySettings.getInstance().state.enabled) return
                Foundation.toStringViaUTF8(Foundation.invoke(pasteboard, "stringForType:", Foundation.nsString(PASTEBOARD_TEXT_TYPE)))
            } finally {
                pool.drain()
            }
            if (text.isNullOrEmpty()) return
            ApplicationManager.getApplication().invokeLater { cleanCopied(text, "system clipboard") }
        } catch (e: Exception) {
            thisLogger().warn("Watching the pasteboard failed", e)
        }
    }

    /** On the UI thread: replaces the clipboard content when [text] was copied in the terminal and cleaning changes it. */
    private fun cleanCopied(text: String, source: String) {
        val settings = CleanCopySettings.getInstance()
        if (rewriting || !settings.state.enabled) return
        if (!copiedFromTerminal()) {
            thisLogger().debug("Left a copy alone ($source): the focus is not in the terminal")
            return
        }
        val cleaned = TextCleaner.clean(text, settings.options())
        if (cleaned == text) return

        rewriting = true
        try {
            CopyPasteManager.getInstance().setContents(clipboardContent(cleaned, settings))
            thisLogger().info("Cleaned a terminal copy ($source): ${text.length} -> ${cleaned.length} chars")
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

    override fun dispose() {
        pasteboardWatcher?.cancel(false)
    }

    companion object {
        const val TERMINAL_TOOL_WINDOW_ID = "Terminal"
        private const val WATCH_INTERVAL_MS = 300L
        private const val PASTEBOARD_TEXT_TYPE = "public.utf8-plain-text"

        /**
         * The cleaned text for the clipboard. With a table in it there is an HTML version next to the plain text:
         * chats and mail programs like Teams or Outlook show a Markdown table as plain characters, but paste HTML
         * as a real table.
         */
        fun clipboardContent(cleaned: String, settings: CleanCopySettings): Transferable {
            val html = if (settings.state.convertTables && settings.state.tablesAsHtml) TextCleaner.htmlWithTables(cleaned) else null
            return if (html == null) StringSelection(cleaned) else TextTransferable(html, cleaned)
        }
    }
}
