---
name: prepare-commit
description: >-
  Prepares safe, well-scoped Git commits by inspecting status and diffs,
  checking unrelated changes, invoking readme-maintenance, verifying test and
  Javadoc currency, and proposing Conventional Commit messages. Use this skill
  when the user asks to prepare a commit, stage changes, write a commit message,
  or get ready to commit or push. Never commits, pushes, amends, or discards
  changes without explicit approval.
---

# Prepare Commit

Guide the user to a clean, minimal, verified commit while preventing accidental
changes.

## Hard Restrictions

- **Never** commit without explicit user approval of the staged file list and
  exact commit message.
- **Never** push, amend commits, rebase, force-push, or discard/reset working
  tree changes automatically.
- **Never** stage `.env`, credentials, secrets, IDE noise (`.idea/`,
  `.DS_Store`), or unrelated changes.
- **Always** invoke the `readme-maintenance` skill before every commit.

## Repository Git Conventions

- **Commit format**: Conventional Commits matching `git log` history:
  `<type>` or `<type>(<scope>): <summary>`
  Observed types: `feat`, `fix`, `test`, `docs`, `chore`, `style` (plus
  `refactor` when applicable). Observed scopes include module/area names such
  as `identity`, `auth`, `user`, `db`, `error`, `validation`.
- **Commit language**: Recent commits (`c5e8722`, `800a158`) use English
  imperative summaries without a trailing period; keep it clear and consistent
  with the current branch's recent history (note earlier commits were in
  Portuguese).
- **Pre-push & CI checks**: `.githooks/pre-push` and
  `.github/workflows/ci-cd.yml` run:
  1. `./mvnw test` (includes `ModularityTests` and `OmnibusApplicationTests`)
  2. `./mvnw spotless:check`
  3. `./mvnw checkstyle:check`

## Preparation Workflow

1. **Inspect working tree**:
   - Run `git status --short`, `git diff`, `git diff --cached`, and
     `git log -n 5 --oneline` (to match branch style).
   - Separate intended changes from **unrelated**, accidental, or untracked
     files (especially secrets or local config).
2. **Invoke `readme-maintenance`**:
   - Read and follow `.agents/skills/readme-maintenance/SKILL.md` against the
     pending changes.
   - Include its explicit result (`Updated`, `Updates Proposed`, or
     `No update needed`) in the commit readiness report.
3. **Check tests and Javadocs**:
   - Confirm whether changed behavior needs new or updated tests (flag
     `test-engineering` if gaps exist).
   - Confirm whether changed public APIs, ports, interfaces, events, or
     contracts need Javadoc updates (flag `javadoc-maintenance` if outdated).
   - If Java files changed, verify whether `./mvnw test`,
     `./mvnw spotless:check`, and `./mvnw checkstyle:check` have been run (run
     them only if appropriate, or clearly mark them as not yet run).
4. **Propose commit plan and wait for approval**:
   - **Files to stage**: Exact list of approved paths (suggest splitting into
     separate commits if multiple unrelated concerns are present).
   - **Excluded files**: Unrelated/untracked files left unstaged.
   - **README status**: Explicit output from `readme-maintenance`.
   - **Tests / Javadocs / Quality checks**: Status of each.
   - **Proposed commit message(s)**: Conventional Commit message (subject ≤ 72
     chars, optional concise body explaining *why*).
5. **After explicit approval only**:
   - Stage **only** the approved files (`git add <file1> <file2> ...`, never
     blind `git add .` or `git add -A` when unrelated files exist).
   - Confirm staged diff with `git diff --cached --stat`.
   - Execute `git commit -m "..."` only once the user explicitly approves
     committing.
   - Do **not** push or amend.
