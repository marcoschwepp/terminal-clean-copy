# Terminal Clean Copy

PhpStorm/IntelliJ plugin: text copied from the built-in terminal is cleaned right away - made for Claude Code,
whose output pads every line with spaces up to the window width.

- removes trailing whitespace (the padding)
- removes Claude Code markers (`⏺`, `⎿`) and panel borders (`│ … │`)
- removes the indentation all lines share
- optional, experimental: joins wrapped lines back into paragraphs

Settings: **Settings → Tools → Terminal Clean Copy**.
Fallback: **Edit → Clean Clipboard Text** cleans whatever is on the clipboard (assign a shortcut under Keymap).

Supports PhpStorm and the other IntelliJ-based IDEs from 2025.3 (build 253) on.

## How it works

The plugin listens to the IDE clipboard (`CopyPasteManager`). When something is copied while the focus is in the
Terminal tool window, it replaces the clipboard content with the cleaned text. In 2025.3 and 2026.3 the terminal's
copy, copy-block and copy-on-selection all go through that clipboard, so no terminal engine API is needed.
After installing the plugin without a restart, the automatic cleaning starts with the next project that is opened.

## Build and run

Needs a JDK 17+ to run Gradle (the JBR bundled with the IDE works). The JDK 21 toolchain for compiling is downloaded
automatically when none is installed.

```bash
./gradlew test          # unit tests of the text cleaning
./gradlew runIde        # sandbox PhpStorm 2025.3 with the plugin
./gradlew runLocalIde -PlocalIdePath=/Users/<you>/Applications/PhpStorm.app   # try it in an installed IDE
./gradlew buildPlugin   # build/distributions/terminal-clean-copy-<version>.zip
./gradlew verifyPlugin  # JetBrains Plugin Verifier against the versions in verifyIdeVersions
```

Install the zip via **Settings → Plugins → ⚙ → Install Plugin from Disk…**.

## Publishing to the JetBrains Marketplace

### Once

1. Sign in at [plugins.jetbrains.com](https://plugins.jetbrains.com) with your JetBrains account and accept the
   developer agreement.
2. Upload the first version by hand: **Upload plugin** → `build/distributions/terminal-clean-copy-<version>.zip`,
   license MIT. JetBrains reviews every new plugin and version (usually a few working days).
3. Create a signing key and certificate (keep `private.pem` and the password out of the repo):
   ```bash
   openssl genpkey -aes-256-cbc -algorithm RSA -out private_encrypted.pem -pkeyopt rsa_keygen_bits:4096
   openssl rsa -in private_encrypted.pem -out private.pem
   openssl req -key private.pem -new -x509 -days 3650 -out chain.crt
   ```
4. Create a Marketplace token: profile → **My Tokens**.
5. For the release workflow, add the repository secrets `CERTIFICATE_CHAIN` (content of `chain.crt`),
   `PRIVATE_KEY` (content of `private.pem`), `PRIVATE_KEY_PASSWORD` and `PUBLISH_TOKEN`.

### Each release

1. Raise `pluginVersion` in `gradle.properties` and add a `## [<version>]` section to `CHANGELOG.md` - its bullet
   list becomes the change notes on the Marketplace.
2. Push a tag `v<version>`: the release workflow tests, verifies, signs and publishes the plugin and attaches the zip
   to a GitHub release. Locally the same works with the secrets as environment variables:
   ```bash
   ./gradlew verifyPlugin signPlugin publishPlugin
   ```
