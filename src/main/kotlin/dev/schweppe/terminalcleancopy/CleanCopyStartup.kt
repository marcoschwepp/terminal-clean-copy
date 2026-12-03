package dev.schweppe.terminalcleancopy

import com.intellij.openapi.components.service
import com.intellij.openapi.project.Project
import com.intellij.openapi.startup.ProjectActivity

/** Creates the clipboard listener once the first project is open. */
class CleanCopyStartup : ProjectActivity {
    override suspend fun execute(project: Project) {
        service<TerminalClipboardCleaner>()
    }
}
