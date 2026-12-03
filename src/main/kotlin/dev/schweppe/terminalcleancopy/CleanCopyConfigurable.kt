package dev.schweppe.terminalcleancopy

import com.intellij.openapi.options.BoundConfigurable
import com.intellij.openapi.ui.DialogPanel
import com.intellij.ui.dsl.builder.bindSelected
import com.intellij.ui.dsl.builder.panel

/** Settings → Tools → Terminal Clean Copy. */
class CleanCopyConfigurable : BoundConfigurable("Terminal Clean Copy") {
    private val state = CleanCopySettings.getInstance().state

    override fun createPanel(): DialogPanel = panel {
        row { checkBox("Clean text copied from the terminal").bindSelected(state::enabled) }
        indent {
            row { checkBox("Remove trailing whitespace").bindSelected(state::trimTrailingWhitespace) }
            row { checkBox("Remove Claude Code markers (⏺, ⎿) and panel borders").bindSelected(state::stripMarkers) }
            row { checkBox("Remove shared indentation").bindSelected(state::dedent) }
            row { checkBox("Join wrapped lines into paragraphs (experimental)").bindSelected(state::unwrap) }
        }
    }
}
