# Releasing

## Once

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

## Each release

1. Raise `pluginVersion` in `gradle.properties` and add a `## [<version>]` section to `CHANGELOG.md` - its bullet
   list becomes the change notes on the Marketplace.
2. Push a tag `v<version>`: the release workflow tests, verifies, signs and publishes the plugin and attaches the zip
   to a GitHub release. Locally the same works with the secrets as environment variables:
   ```bash
   ./gradlew verifyPlugin signPlugin publishPlugin
   ```
