# Security Policy

## Supported versions

Security fixes are currently applied to the latest version on the default branch. There are no separately maintained release branches yet.

## Reporting a vulnerability

Please do not publish API keys, passwords, private URLs, or exploitable vulnerability details in a public issue.

Use GitHub's **Report a vulnerability** option in the repository's Security tab to send a private report. Include:

- A clear description of the issue and its impact.
- Reproduction steps or a proof of concept that does not expose real credentials.
- Affected app version, Android version, and device details.
- Any suggested mitigation, if known.

The maintainer will review reports and coordinate a fix before public disclosure when practical.

## Credential handling

- Never commit real provider API keys, OpenCode passwords, keystores, or signing credentials.
- Use HTTPS for OpenCode servers reachable outside a trusted local network.
- Report any suspected credential exposure immediately and revoke the affected key with its provider.
