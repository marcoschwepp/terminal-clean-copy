# Changelog

## [0.2.0]

- Tables drawn with box characters, like the ones Claude Code renders, are copied as Markdown tables; cells wrapped over several lines are joined again
- Teams, Outlook, Word and other rich text editors paste such a table as a real table
- macOS: also cleans what Claude Code copies itself in fullscreen mode, which does not go through the IDE clipboard
- New settings for the table conversion (on by default)

## [0.1.0]

- Cleans text copied from the Terminal tool window: removes the trailing whitespace terminal UIs like Claude Code pad every line with
- Removes Claude Code markers (⏺, ⎿), panel borders and the indentation all copied lines share
- Optional, experimental: joins wrapped lines back into paragraphs
- Settings under Tools → Terminal Clean Copy, plus Edit → Clean Clipboard Text to clean the clipboard by hand
