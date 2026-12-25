# Upstream failures are silent by design

This is a decision by the project owner, not a bug. The service is a simple proxy for Home Assistant, and it intentionally turns a missing or unusable Oref answer into a normal "no alert" answer.

When Oref returns an error status, can't be reached, times out, or sends an empty body, broken JSON or JSON of the wrong shape:

| Endpoint | Status | Body |
|---|---|---|
| `/current` | 200 | `alert: false`, with `current` holding empty strings and `data: null` |
| `/history` | 200 | `history: []` |

It is accepted that Home Assistant can't tell "no alert" from "Oref is unavailable". The tests that assert this for 404, 500 and bad JSON are correct; they protect the decision.

## Do not

- Report this behaviour, or the tests that assert it, as a review finding.
- Return 5xx, add an error, status or "stale" field, or let an upstream exception reach the client.
- Raise the log level of connection failures or empty bodies. They are at debug on purpose: Home Assistant polls every few seconds and an empty body is the normal case.

Change any of this only when the user explicitly asks to.

## Still a bug

The decision covers unusable upstream answers only. These remain real defects:

- A valid Oref alert that is dropped, altered or reported as `alert: false`.
- An upstream failure that escapes as a 5xx or a different body, which breaks the table above.
- `alert: true` when Oref sent no alert (outside test and mock modes).

## Timeouts

Both Oref calls have a connect and a read timeout, set in `OrefAlertsServiceApplication` (`oref.timeout.connect`, `oref.timeout.read`). A timeout ends in the same quiet answer. The read timeout covers the whole call, including connecting, so keep it below the 30 seconds that the README tells Home Assistant to wait.
