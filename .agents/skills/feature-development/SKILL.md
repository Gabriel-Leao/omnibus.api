---
name: feature-development
description: >-
  Coordinates end-to-end incremental implementation of new features in Omnibus
  API following Spring Modulith boundaries and Hexagonal Architecture. Use this
  skill when the user asks to design, plan, or implement a new feature, endpoint,
  use case, event flow, or module capability. Coordinates with test-engineering,
  javadoc-maintenance, architecture-review, and readme-maintenance as needed.
---

# Feature Development

Coordinate new feature work safely and incrementally within Omnibus API's
Spring Modulith and Hexagonal Architecture.

## Workflow

### 1. Understand Requirements
- Clarify the functional goal, acceptance criteria, error cases, security rules
  (roles, authentication, anti-enumeration), and public API / event contracts.
- Ask clarifying questions before coding if requirements are ambiguous.

### 2. Inspect Existing Code & Boundaries
- Inspect relevant modules (`kernel`, `identity`, `notification`, or any new
  module), their `package-info.java` files, existing use cases, ports,
  adapters, events, Flyway migrations, and tests.
- Check whether `kernel` already provides shared infrastructure (base
  exceptions, JWT filter, tracing, validation) before adding anything new.
- Preserve existing module communication rules: cross-module interaction goes
  through `@NamedInterface("events")` plain `record` events or shared `kernel`
  types—never direct calls into another module's internals.

### 3. Map Impact & Prepare Implementation Plan
Identify every component affected:
- **Module(s)**: Existing module or proposed new `@ApplicationModule`.
- **Domain**: Models, enums, invariants, domain exceptions, outbound
  `domain.port.out.*Port` interfaces (only for real boundaries).
- **Application**: Inbound `*UseCase` interfaces, `*Service` implementations,
  `@Transactional` boundaries, published events.
- **Adapters**: Inbound web controllers/DTOs/validators, outbound persistence
  entities/repositories/MapStruct mappers, security/Redis/external adapters.
- **Listeners & Cross-module**: Any `@ApplicationModuleListener` consumers in
  other modules (e.g., `notification`).
- **Database & Config**: Flyway migrations (`src/main/resources/db/migration/`),
  `application*.yml|yaml`, `.env.example`, `SecurityConfig`.
- **Tests & Docs**: Unit/integration/`ModularityTests`, Javadocs, `README.md`.

Present a concise, incremental implementation plan and **ask for explicit
approval** before making significant architectural changes (new modules,
cross-module contracts, security rules, DB schema/migrations, or public API
changes) or touching unrelated functionality.

### 4. Implement Incrementally
- Build in small, cohesive steps following existing conventions (e.g., domain
  model & rules → port → application use case/service & events → adapters →
  migrations/config).
- Avoid unnecessary abstractions, speculative extension points, or extra ports
  for intra-module collaborators.
- Keep formatting compliant with Google Java Format (Spotless) and Checkstyle
  (`google_checks.xml`).

### 5. Coordinate Supporting Skills
- **`test-engineering`**: Add or update unit tests (domain, service, adapter,
  controller/validator) and run `ModularityTests` when module boundaries or
  events change. Report actual test outcomes.
- **`javadoc-maintenance`**: Document new/changed public APIs, interfaces,
  ports, events, and contracts in British English.
- **`architecture-review`**: Perform a read-only architectural consistency
  check on the resulting diff before finishing (use `architecture-remediation`
  only for approved fixes).
- **`readme-maintenance`**: Check whether `README.md` needs updating (new
  features, endpoints, env vars, migrations, modules, roadmap status). It will
  also run before committing via `prepare-commit`.

### 6. Hand Off Cleanly
- Summarize changes made, test/quality results (`./mvnw test`,
  `./mvnw spotless:check`, `./mvnw checkstyle:check` when run), architectural
  review status, and whether `README.md` needs updating.
- Do **not** commit or push; use `prepare-commit` when the user is ready to
  commit.
