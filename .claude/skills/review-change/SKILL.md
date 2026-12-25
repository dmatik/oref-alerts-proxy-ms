---
name: review-change
description: Review a change in this project with its specialised reviewer agents and merge their findings. Use when the user asks to review their work, a branch, a path or a PR here.
argument-hint: "[PR number, branch or path]"
---

# Review a change

Target: $ARGUMENTS

You are the orchestrator. Agents report to you; you decide what is real.

1. **Get the diff.** With no target, review the current branch against `main` plus uncommitted and untracked files. For a PR, use `gh pr diff` and read its description. If there is nothing to review, say so and stop.

2. **Choose reviewers** by the files changed:

   | Changed | Reviewers |
   |---|---|
   | `src/main/**` | `code-reviewer`, `contract-reviewer`, `test-reviewer` |
   | `src/test/**` only | `test-reviewer` |
   | `pom.xml`, `Dockerfile`, `.mvn/**`, `mvnw*`, `.github/**`, `VERSION` | `release-reviewer`; add `contract-reviewer` for Spring, Jackson or `org.json` upgrades |
   | `README.md` | `contract-reviewer` |
   | Other docs, `.claude/**` | none; review it yourself |

   For a change of a few obvious lines, review it yourself instead of starting agents.

3. **Run them in parallel**, in one message. Give each the exact target, how to get the diff (including untracked files), and the purpose of the change.

4. **Run the build once yourself** while they work: `./mvnw -B verify`. Only you run Maven. For a PR that isn't checked out, read its CI result instead of switching branches.

5. **Check every finding** against the code. Drop duplicates, anything you can't support with a concrete failure, problems that predate the change, and anything `.claude/rules/silent-fallback.md` marks as intended.

6. **Report**, most severe first: `file:line`, what goes wrong, the fix. Then the build result, which reviewers ran, and a verdict: ready, or what must change first.

Don't edit code or post to GitHub unless the user asks.
