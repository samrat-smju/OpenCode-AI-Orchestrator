# Changelog

Notable changes to this project are documented here.

## Unreleased

- Corrected the repository's MIT license text.
- Added a Windows Gradle wrapper script and documented build requirements.
- Removed a reference to an ignored repository-local debug keystore; clean clones now use Gradle's standard debug signing.
- Added GitHub Actions to run unit tests and assemble a debug APK.
- Removed unused build-time Secrets and Google Services plugins.
- Removed the hard-coded JVM test-key fallback from production credential encryption.
- Sent Gemini API keys in an HTTP header rather than a query string.
- Avoided guessing that all models from selected providers are free.
- Restricted cleartext HTTP permission to debug builds; release builds default to HTTPS-only traffic.
- Updated the app-label resource test and added a regression test for rejection of the legacy fixed test-key format.
- Limited push-triggered CI to the default branch so pull-request builds do not run twice.
