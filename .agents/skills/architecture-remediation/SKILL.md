---
name: architecture-remediation
description: >-
  Investigates and remediates approved findings from architecture reviews in
  Omnibus API. Use this skill when the user approves fixing architectural
  violations, boundary leaks, circular dependencies, or misplaced
  responsibilities identified by architecture-review. Do not use this skill to
  perform an initial read-only review or to redesign the architecture without
  explicit approval.
---

# Architecture Remediation

Fix **approved** architectural findings incrementally while preserving existing
behavior, public contracts, and module boundaries.

## Preconditions and Guardrails

- Start from verified findings (typically produced by `architecture-review`).
- **Verify every finding against the actual code** before proposing a fix.
  Discard or correct stale or inaccurate findings.
- **Require explicit user approval** of the remediation plan before editing any
  files.
- **Never** alter security policies (`SecurityConfig`, `@PreAuthorize`, JWT
  validation, anti-enumeration behavior/timing), business rules, database schema
  or behavior, or public HTTP/event contracts without explicit approval.
- Keep changes minimal and scoped to the approved finding. Do not refactor
  unrelated code or introduce speculative abstractions.
- Preserve Spring Modulith boundaries (`kernel` open/shared, `identity` closed
  with `identity.event` as `@NamedInterface("events")`, `notification` closed)
  and Hexagonal dependency direction.

## Risk Classification

Classify each finding before planning:

- **Low**: Internal structural cleanup with zero runtime, API, security, or DB
  impact (e.g., moving a misplaced internal class, tightening visibility,
  routing a controller through its existing `*UseCase` interface).
- **Medium**: Cross-package or cross-module refactoring, new ports/adapters for
  real boundaries, event record changes within the codebase, or Spring wiring
  changes.
- **High**: Any change touching security policies, `@Transactional` boundaries,
  domain invariants, Flyway migrations / JPA mappings, async execution semantics,
  or public HTTP / `@NamedInterface` event contracts. Always highlight High-risk
  items and obtain explicit sign-off on each before implementing.

## Remediation Workflow

1. **Verify findings**: Read every affected file, its callers, its
   `package-info.java`, and its existing tests. Confirm the issue truly exists.
2. **Assess risk and scope**: Classify each finding (`Low` / `Medium` / `High`),
   identify affected modules, ports, adapters, services, events, and tests.
3. **Present implementation plan**: List:
   - Exact files to create, edit, move, or delete.
   - Step-by-step incremental plan (smallest safe change first).
   - Risk level and any behavior, security, DB, or contract impacts.
   - Verification commands to run afterward.
   Stop and wait for explicit approval.
4. **Implement incrementally**: Apply approved changes step by step, following
   existing repository conventions (MapStruct mappers, Lombok, Google Java
   Format via Spotless, Checkstyle `google_checks.xml`).
5. **Update tests and docs where affected**: Keep tests accurate (use
   `test-engineering` if new coverage is needed) and update affected Javadocs
   (use `javadoc-maintenance` if public contracts move or change). Never weaken
   existing assertions to make refactored code pass.
6. **Verify**:
   - Run `./mvnw test -Dtest=ModularityTests` when module boundaries or packages
     changed.
   - Run targeted tests for every modified class/module (or `./mvnw test`).
   - Run `./mvnw spotless:check` and `./mvnw checkstyle:check` when Java files
     changed.
   - Report exact command outputs (pass/fail and any skipped checks, such as
     Docker-dependent `OmnibusApplicationTests`).

## Report Format

Summarize completed remediation with:

1. **Resolved Findings**: Each finding, risk level, and files changed.
2. **Deferred / Unchanged Findings**: Anything held back pending approval or
   found to be a non-issue.
3. **Verification Results**: Exact test and quality check outcomes.
4. **Follow-ups**: Note if `README.md` or another module needs attention.
