# Online-First Multi-Agent Roadmap

## Product direction

Evolve OpenCode AI Orchestrator into an online-first AI workspace controlled from Android. The Android app remains the user's product and brand. The existing API Model Manager and its configured providers remain available.

## Product identity

Preserve the repository ownership and existing project identity. Before release, make the app identity explicit through the chosen app name, launcher icon, application label, About screen, package/application ID review, and author/maintainer attribution. Do not replace the owner's branding with provider branding.

## Existing capabilities to preserve

- Chat workspace, projects, conversations, and project context.
- Existing API-key manager and encrypted key storage.
- Existing model catalog and model selection.
- Existing quota/cooldown fallback behavior.
- Existing theme and responsive layouts.

## Target architecture

1. **Android client:** Chat, projects, agent workspace, connection status, and settings.
2. **Account connections:** Provider-specific, official authentication flows only. Store short-lived credentials securely and never collect provider passwords directly.
3. **API connections:** Retain API keys as a separate connection type. Subscription login must never be represented as API access unless the provider explicitly supports it.
4. **Online orchestration backend:** Authenticated task API, provider adapters, task queue, execution state, usage/error reporting, and secure secret handling.
5. **Multi-agent workflow:** Planner, specialist workers, reviewer, and final synthesizer. Each agent receives only the task context it needs; users can inspect each agent's contribution.
6. **Routing and fallback:** Select providers by task capability, connection availability, user preference, and usage limits. Explain when a provider cannot be used.
7. **Observability and safety:** Per-task logs without secrets, cancellation, timeouts, rate-limit handling, and explicit confirmation before consequential external actions.

## Phased implementation

### Phase 1 — Foundation
- Add product branding and an About/ownership surface.
- Introduce distinct account-connection and API-key domain models.
- Add an agent workspace navigation entry and connection-status UI.
- Keep current API model flows working.

### Phase 2 — Authentication adapters
- Integrate only providers' documented sign-in/authorization mechanisms.
- Verify each provider's current plan eligibility and third-party-use terms.
- Do not extract browser cookies, private tokens, or undocumented session credentials.

### Phase 3 — Online orchestration
- Define backend API contracts and provider adapter interfaces.
- Add task creation, progress streaming/polling, cancellation, and result persistence.
- Keep provider secrets on the trusted backend where possible.

### Phase 4 — Multi-agent execution
- Implement planner, specialist, reviewer, and synthesis stages.
- Add configurable parallelism, budgets, retry limits, and traceable outputs.

### Phase 5 — Validation and release
- Add unit/integration/UI tests, CI build checks, security review, and a signed release process.
- Produce a debug APK for testing before any production release.

## Important constraints

- No offline model server is required for the online-first product.
- The Android app must not claim that a subscription login provides API access.
- ChatGPT Go, regular Kimi Chat, and Antigravity entitlements must be checked against the official supported integration route before enabling a connector.
- Keep API-key support as a fallback and independent connection method.
- Never hard-code secrets or send provider credentials to analytics/logging.
