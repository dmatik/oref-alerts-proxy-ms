---
name: develop
description: Take a feature, fix or refactoring in this project from request to reviewed code using the developer, test and reviewer agents. Use when the user asks for the full development workflow.
argument-hint: "<what to build or fix>"
---

# Develop a change

Task: $ARGUMENTS

You are the orchestrator. You own the scope, the acceptance criteria and the final result.

1. **Understand.** Read the relevant code and `.claude/rules/`. Write short acceptance criteria. Ask the user first if the task would change anything in `api-contract.md` or `silent-fallback.md`, or if it can reasonably mean two different things.

2. **Prepare.** Check `git status` and leave existing uncommitted work alone. If on `main`, create a branch such as `fix/...` or `feat/...`.

3. **Pick a route.**

   | Task | Route |
   |---|---|
   | A few obvious lines, docs or config | Do it yourself |
   | Behaviour change or bug fix | `test-engineer` writes failing tests, then `developer` makes them pass |
   | Refactoring | `developer` only; existing tests stay unchanged |
   | Tests only | `test-engineer` only |

   Run these agents one after another, never at the same time: they share the working tree and `target/`. Give each the criteria, the relevant files and the previous agent's result.

4. **Check the work yourself.** Read the diff. Confirm that it meets the criteria, that no test was weakened and that nothing unrelated changed.

5. **Review.** Follow `.claude/skills/review-change/SKILL.md` on the result.

6. **Fix.** Send confirmed blocker and should-fix findings to `developer`, or to `test-engineer` for test problems, and review the fixes. After two rounds, stop and bring what remains to the user.

7. **Finish.** `./mvnw -B verify` must pass on the final code. Report what changed, the test results, and any open findings.

Commit, push or open a PR only when the user asks.
