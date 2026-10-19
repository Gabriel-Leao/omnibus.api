---
name: readme-maintenance
description: >-
  Audits and updates README.md so it accurately reflects Omnibus API's actual
  implementation, architecture, setup, configuration, tests, and CI pipeline.
  Use this skill before every commit, after implementing features or refactors,
  or whenever the user asks to verify or update README.md.
---

# README Maintenance

Keep `README.md` truthful, current, and consistent with the repository. This
skill **must be invoked before every commit** (including via `prepare-commit`).

## Repository Conventions

- **Language**: **British English** (see commit `1e7d09f` — e.g. `modelling`,
  `authorisation`, `standardised`, `recognise`, `Licence`).
- **Structure**: Preserve existing sections and ordering where reasonable:
  project status, Technology Stack, OpenAPI/Swagger UI, Architecture (modules,
  dependency rule, `ModularityTests`, package structure), feature sections
  (accounts, auth, OTP, staff, email notifications), Data Modelling,
  Environment Configuration, Running the Project, CI, Code Quality and Testing,
  Roadmap, and Licence.

## Audit Checklist

Compare `README.md` directly against actual repository files (never guess):

- [ ] **Versions & stack**: Verify dependency versions and tools against
      `pom.xml` and `docker-compose.yml` (e.g., Java, Spring Boot, Spring
      Modulith, PostgreSQL, Redis, Checkstyle, Spotless).
- [ ] **Modules & package structure**: Verify module names, `@ApplicationModule`
      types, `@NamedInterface` packages, events, and directory tree against
      `src/main/java`.
- [ ] **Features & endpoints**: Verify documented routes, HTTP statuses, auth
      requirements, and roadmap checkboxes against controllers and
      `SecurityConfig`.
- [ ] **Data modelling & migrations**: Verify schema descriptions against
      `src/main/resources/db/migration/`.
- [ ] **Environment & setup**: Verify environment variables and commands against
      `.env.example`, `src/main/resources/application*.yml|yaml`, and
      `docker-compose.yml`.
- [ ] **Tests & CI**: Verify test classes, commands, Docker requirements, and
      CI/hook steps against `src/test/java`, `.githooks/pre-push`, and
      `.github/workflows/ci-cd.yml`.

## Rules and Restrictions

- **Never** document nonexistent, planned-as-implemented, or unverified
  functionality. Keep pending work clearly marked in the Roadmap or status note.
- **Preserve** existing structure and tone; prefer minimal, targeted edits over
  rewriting entire sections.
- **Do not** silently edit unrelated sections during a focused task—report
  pre-existing drift separately as an observation unless asked to fix it.
- **Explicitly report when no update is needed** (e.g.
  *"README.md review: no update needed"*), stating what was checked.
- Do not modify application source code or create commits.

## Output Format

1. **Status**: `Updated`, `Updates Proposed`, or `No update needed`.
2. **Checked Against**: Key files inspected (e.g., `pom.xml`, controllers,
   migrations, diff).
3. **Changes Made / Proposed**: Concise list of exact sections updated (or
   proposed for approval) with reasons.
4. **Pre-existing Drift (if noticed)**: Out-of-scope discrepancies spotted
   during inspection, left untouched until approved.
