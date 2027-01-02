# Testing strategy

Use the lowest level that can catch the bug.

| Level | Where | Use it for |
|---|---|---|
| Unit | `service/*Test` | Branches in the service, body cleaning in the interceptors, test modes, upstream URL settings. No Spring context, except a minimal one to check the `OREF_URL_*` variables; pass other environment values through the constructor's `envProvider`. |
| Integration | `CurrentAlertTest`, `HistoryTest` | The real beans wired together, with Oref replaced by `MockRestServiceServer`. |
| E2E | `e2e/*E2ETest`, tagged `e2e` | What Home Assistant sees over HTTP: status, JSON body, content type. Oref is replaced by `OrefStubServer`, or by `StalledServer` for timeouts. |

## What a change needs

- Service or interceptor logic: unit tests, plus E2E if the HTTP answer changes.
- `RestClient` beans, converters or headers: integration and E2E. Unit tests build their own clients, so they don't see changes to the beans.
- Response records or controller: E2E on the JSON itself.
- Bug fix: a test that fails before the fix, for the expected reason.
- Dependency update: the full existing suite, no new tests.
- Refactoring: existing tests pass unchanged.

## Upstream inputs to consider

Valid alert; BOM, control characters or `text/plain`; empty or whitespace body; malformed JSON; wrong JSON shape; 404; 500; connection failure; a stalled response. All but the first two must end in the quiet answer from `silent-fallback.md`. Cover `/current` and `/history` separately, since each has its own interceptor.

## Rules

- Never call the real Oref site or any other outside host. Use `MockRestServiceServer`, `OrefStubServer` or `StalledServer`.
- Never delete, skip or loosen a test to get a green build. If a test looks wrong, tell the user.
- Compare whole response objects or JSON values, including the Hebrew text, rather than checking for non-null.
- With `MockRestServiceServer`, call `verify()` so that a request that was never made fails the test.
- Name tests `method_condition_result`.
- No sleeps and no fixed ports.

Known gap: connection failure is tested only by making a mocked builder throw. No test uses a real refused connection.
