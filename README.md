# Terminal Clean Copy

PhpStorm/IntelliJ plugin: text copied from the built-in terminal is cleaned right away - made for Claude Code,
whose output pads every line with spaces up to the window width.

- removes trailing whitespace (the padding)
- removes Claude Code markers (`⏺`, `⎿`) and panel borders (`│ … │`)
- turns tables drawn with box characters (`┌─┬─┐`) into Markdown tables and joins their wrapped cells; Teams,
  Outlook, Word and other rich text editors paste them as real tables
- removes the indentation all lines share
- optional, experimental: joins wrapped lines back into paragraphs

Settings: **Settings → Tools → Terminal Clean Copy**.
Fallback: **Edit → Clean Clipboard Text** cleans whatever is on the clipboard (assign a shortcut under Keymap).

Supports PhpStorm and the other IntelliJ-based IDEs from 2025.3 (build 253) on.

## Installation

**Settings → Plugins → Marketplace**, search for *Terminal Clean Copy* and install it. Restart the IDE afterwards -
without a restart the automatic cleaning only starts with the next project that is opened.

## How it works

The plugin listens to the IDE clipboard (`CopyPasteManager`). When something is copied while the focus is in the
Terminal tool window, it replaces the clipboard content with the cleaned text. In 2025.3 and 2026.3 the terminal's
copy, copy-block and copy-on-selection all go through that clipboard, so no terminal engine API is needed.

Claude Code in fullscreen mode (`"tui": "fullscreen"`) selects and copies on its own, past the IDE. On macOS the
plugin therefore also watches the change counter of the system pasteboard and cleans text that lands there while the
focus is in the terminal. On other systems use **Edit → Clean Clipboard Text** for such copies.

A copy with a table carries two versions: the Markdown text, and HTML with a real table for programs that paste
rich text.

## Development

Needs a JDK 17+ to run Gradle (the JBR bundled with the IDE works). The JDK 21 toolchain for compiling is downloaded
automatically when none is installed.

```bash
./gradlew test          # unit tests of the text cleaning
./gradlew runIde        # sandbox PhpStorm 2025.3 with the plugin
./gradlew runLocalIde -PlocalIdePath=/Users/<you>/Applications/PhpStorm.app   # try it in an installed IDE
./gradlew buildPlugin   # build/distributions/terminal-clean-copy-<version>.zip
./gradlew verifyPlugin  # JetBrains Plugin Verifier against the versions in verifyIdeVersions
```

Install a locally built zip via **Settings → Plugins → ⚙ → Install Plugin from Disk…**.

## License

[MIT](LICENSE)
