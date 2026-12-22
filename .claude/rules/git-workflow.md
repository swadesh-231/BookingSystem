# Git workflow

Work directly on `master`; don't ask about branches and don't create them.

## Commit after every change

- After each finished change, commit it right away without asking. One commit per change.
- Use the `commit-commands:commit` skill; don't hand-roll the steps.
- `./gradlew build` must pass first (needs a reachable PostgreSQL; use a disposable database, because tests can drop tables). If it fails, fix it or report it; don't commit.
- Stage files by name, never `git add -A`. Leave out unrelated changes and mention them.

## Commit messages

- One line, no body: `feat|fix|docs|chore|refactor|style: <specific change>`. Lowercase, imperative, under 72 chars, no period.

## Push

- Push only when the user asks, each time.

## Never

- Claude attribution of any kind in commits.
- `--author`, or changing `git config user.*`.
- Force-push or rewriting pushed history.
