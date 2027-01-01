# oref-alerts-proxy-ms

A deliberately simple Spring Boot proxy that fetches Pikud Ha-Oref alerts and serves them to Home Assistant as clean JSON. Keep it simple: no caching, retries, persistence or new layers unless the user asks.

- `GET /current`: the active alert, `{alert, current}`
- `GET /history`: recent alerts, `{history: [...]}`

Request path: `OrefAlertsController` -> `OrefAlertsService` -> `RestClient` with an interceptor per endpoint that cleans the body (BOM, control characters) before parsing. The two `RestClient.Builder` beans are in `OrefAlertsServiceApplication`.

## Commands

JDK 25 is required. On macOS, if the shell defaults to an older JDK, first run `export JAVA_HOME=$(/usr/libexec/java_home -v 25)`.

- Full check, same tests as CI: `./mvnw -B verify`
- Without E2E: `./mvnw -B test -DexcludedGroups=e2e`
- One class: `./mvnw -B test -Dtest=OrefAlertsServiceUnitTest`

Run one Maven build at a time per checkout, since they share `target/`.

## Rules

- `.claude/rules/silent-fallback.md`: upstream failures are answered quietly **by design**. Read it before changing or reviewing error handling.
- `.claude/rules/api-contract.md`: what Home Assistant users depend on.
- `.claude/rules/testing.md`: which tests a change needs.
- `.claude/rules/dependabot-procedure.md`: follow it when asked to handle Dependabot PRs or alerts.

## Workflow

- `/develop <task>`: implement a change with the developer agents, then review it.
- `/review-change [PR, branch or path]`: run the reviewer agents.
- Commit messages follow Conventional Commits, as in the git history. Work on a branch and merge through a PR.
- Handling Dependabot is an exception to asking before a commit, push or PR: do them, and merge when green, as `.claude/rules/dependabot-procedure.md` describes.
- Never bump `VERSION` or the `pom.xml` project version by hand: the Release workflow does both. Never start the Release or Docker workflow; they publish to Docker Hub.
