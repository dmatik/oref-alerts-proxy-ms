# Dependabot Handling Procedure

Follow these steps, in order, when the user asks to **handle Dependabot** (e.g. "check the new Dependabot PRs", "handle dependabot").

## Exception to the no-autonomous-commit rule
A request to handle Dependabot authorizes, without a further go-ahead:
- merging the green Dependabot PRs (step 2);
- committing fixes to a side branch, pushing it and opening a PR (step 5);
- merging those fix PRs once green (step 5).

Run the whole procedure through to the report without stopping for a go-ahead. The exception does not authorize pushing to `main`, merging a PR that is not green, starting a release or publish workflow, or anything outside this procedure.

## 1. Review open PRs
```bash
gh pr list --state open --json number,title,author,mergeable,mergeStateStatus,statusCheckRollup
```
- Handle the PRs opened by Dependabot; leave other people's PRs alone.
- Check each PR's diff for unexpected changes (major bumps, new packages).
- **Green** means every check run succeeded. A `NEUTRAL` CodeQL summary check counts as green.

## 2. Merge the green PRs
- Only if all related checks are green. Merge one at a time with `gh pr merge <number> --merge`.
- PRs that change the same files can conflict after the previous merge. Comment `@dependabot rebase` on the conflicted PR, then wait for green checks again.
- Leave any red PR open and report why it fails.
- CI does not build the Docker image. Before merging a PR that changes the `Dockerfile`, check out its branch and run `./mvnw -B clean package -DskipTests && docker build .`. If Docker is not running, leave that PR open and report it.

## 3. Check what the merges raised
Wait until the `main` workflows of the **last** merge commit finish (`gh run list --branch main`). Cancelled runs on earlier merge commits are superseded, not failures. Then check:
```bash
gh api 'repos/{owner}/{repo}/dependabot/alerts?state=open&per_page=100'
gh api 'repos/{owner}/{repo}/code-scanning/alerts?state=open'
gh api 'repos/{owner}/{repo}/secret-scanning/alerts?state=open'
gh pr list --state open
```
A scanning call that answers "not enabled" or "no analysis found" has nothing to report; say so.

## 4. Update local `main`
```bash
git switch main
git pull --ff-only
```

## 5. Fix what remains (only if needed)
- Create `fix/<description>` from `main`, fix, and verify with `./mvnw -B verify`.
- Commit, push the side branch and open a **separate** PR with a Conventional Commits title. Do not stop to ask first.
- When every check is green, merge it with `gh pr merge <number> --merge`.
- After it merges, repeat steps 3 and 4. Continue until nothing is left to fix, or report what cannot be fixed.

## 6. Clean build
Start only when everything is merged, including all fix PRs, and local `main` is up to date.
JDK 25 is required (see `CLAUDE.md`, Commands).
```bash
./mvnw -B clean package -DskipTests
```

## 7. Full testing
Run only here, at the end, not after each merge or fix.
```bash
./mvnw -B verify
```
This runs the unit, integration and E2E tests.

If a stage fails, fix it as in step 5 (PR, merge when green), then repeat steps 6 and 7.

## 8. Report
Give the merged PRs, remaining alerts or PRs, any fix PRs, and a table of each test stage with its passed and failed counts.
