package dev.schweppe.terminalcleancopy

import com.intellij.openapi.components.BaseState
import com.intellij.openapi.components.Service
import com.intellij.openapi.components.SimplePersistentStateComponent
import com.intellij.openapi.components.State
import com.intellij.openapi.components.Storage
import com.intellij.openapi.components.service

@Service(Service.Level.APP)
@State(name = "TerminalCleanCopy", storages = [Storage("terminal-clean-copy.xml")])
class CleanCopySettings : SimplePersistentStateComponent<CleanCopySettings.SettingsState>(SettingsState()) {
    class SettingsState : BaseState() {
        var enabled by property(true)
        var trimTrailingWhitespace by property(true)
        var stripMarkers by property(true)
        var dedent by property(true)
        var unwrap by property(false)
        var convertTables by property(true)
        var tablesAsHtml by property(true)
    }

    fun options() = TextCleaner.Options(
        trimTrailingWhitespace = state.trimTrailingWhitespace,
        stripMarkers = state.stripMarkers,
        dedent = state.dedent,
        unwrap = state.unwrap,
        convertTables = state.convertTables,
    )

    companion object {
        fun getInstance(): CleanCopySettings = service()
    }
}
