---
name: architecture-review
description: >-
  Reviews code, changes, or proposed designs against Omnibus API's Spring Modulith
  module boundaries, Hexagonal Architecture (Ports and Adapters), dependency
  direction, and SOLID principles. Use this skill when the user asks for an
  architecture review, boundary check, dependency audit, design review, or to
  evaluate whether a feature, refactor, or pull request fits the repository's
  existing architecture. Do not use this skill to implement changes.
---

# Architecture Review

Perform a read-only architectural review grounded in this repository's actual
structure, conventions, and Spring Modulith verification rules.

## Scope and Restrictions

- This skill is strictly for **reviewing** architecture, not implementing changes.
- **Never** modify application source code, tests, migrations, or config files
  during a review.
- **Never** invent architectural conventions that do not exist in this repository.
- **Never** recommend unnecessary abstractions (for example, do not demand ports
  for intra-module collaborators—see `EmailNotifier`'s Javadoc rationale).
- **Never** redesign the architecture without explicit user approval.
- Always inspect the actual files under review (and related `package-info.java`
  files) before reporting findings.

## Repository Architectural Baseline

Use these verified facts from the codebase as the baseline for reviews:

- **Stack**: Java 21, Spring Boot 4.0.7, Spring Modulith 2.1.1 (JDBC event
  publication registry; `spring.modulith.events.jdbc.schema-initialization.enabled: false`,
  schema managed by Flyway `V2__create_event_publication_table.sql`), MapStruct,
  Lombok, PostgreSQL, Redis, Thymeleaf, JWT (`jjwt`).
- **Entry point**: `OmnibusApplication` declares
  `@Modulithic(sharedModules = "kernel")`.
- **Verification**: `src/test/java/br/com/leao/gabriel/omnibus/ModularityTests.java`
  runs `ApplicationModules.of(OmnibusApplication.class).verify()` and executes
  with `./mvnw test` (also enforced in `.githooks/pre-push` and
  `.github/workflows/ci-cd.yml` alongside `spotless:check` and `checkstyle:check`).
- **Current modules** under `br.com.leao.gabriel.omnibus`:
  - `kernel` — `@ApplicationModule(type = Type.OPEN)` shared module holding
    cross-cutting config (`kernel.config`: `SecurityConfig`, `AsyncConfig`,
    `OpenApiConfig`), web infrastructure (`kernel.adapter.in.web.{exception,filter,security,validation}`),
    JWT parsing (`kernel.adapter.out.security.JwtTokenParser`), and base domain
    exceptions (`kernel.adapter.domain.exception.*`).
  - `identity` — closed `@ApplicationModule`. Organized hexagonally:
    - `identity.domain.model` — domain models and enums (plain Java + Lombok `@Getter`).
    - `identity.domain.exception` — extend base exceptions in `kernel.adapter.domain.exception`.
    - `identity.domain.port.out` — outbound port interfaces (no Spring/JPA dependencies).
    - `identity.application.usecase` — inbound use-case interfaces (`*UseCase`).
    - `identity.application.service` — `@Service`/`@Component` implementations and
      application helpers using `@Transactional` and `ApplicationEventPublisher`.
    - `identity.application.factory` — `AuthenticatedPrincipalFactory`.
    - `identity.adapter.in.web.{controller,dto.request,dto.response,validation}` —
      REST controllers depending on `*UseCase` interfaces (not `*Service` classes).
    - `identity.adapter.out.{persistence.{entity,repository},mapper,security}` —
      outbound adapters implementing `domain.port.out.*Port` (plus
      `UserDetailsServiceImpl` for Spring Security) and MapStruct mappers
      converting between JPA entities and domain models.
    - `identity.event` — `@NamedInterface("events")`, the **only** exposed
      surface of `identity`. Contains plain Java `record` events with simple
      values so listeners never depend on `identity`'s domain model or call back
      into `identity`.
  - `notification` — closed `@ApplicationModule`:
    - `notification.application` — `IdentityNotificationListener` consumes
      `identity.event.*` via `@ApplicationModuleListener`.
    - `notification.adapter.out` — `EmailNotifier` (`@Async`),
      `EmailTemplateRenderer`, and `ThymeleafEmailConfig`. Intentionally has no
      port interfaces because its sole caller lives in the same module.
- **Cross-module communication rules**:
  - Modules communicate through events in `@NamedInterface("events")` packages
    (records carrying self-contained simple values) or via the shared `kernel`
    module.
  - `kernel` must not depend on feature modules (`identity`, `notification`).
  - `notification` may only depend on `identity.event` (never `identity.domain`,
    `identity.application`, or `identity.adapter`) and `kernel`.
  - `identity` must not depend on `notification`.

### Known Existing Nuances (Report accurately; do not treat as new regressions unless expanded)

- `kernel`'s base domain exceptions currently live under
  `kernel.adapter.domain.exception` (not `kernel.domain.exception`).
- `RedisOtpIssuanceRateLimiterAdapter` sits directly in `identity.adapter.out`
  rather than a technology subpackage like `persistence` or `security`.
- `identity.domain.model.TokenType` carries `emailSubject` and `emailTag` strings
  forwarded via `OtpIssuedEvent` / `StaffVerificationEmailEvent`, whereas other
  events keep subjects owned by `notification`.
- `identity.application` intentionally uses Spring annotations (`@Service`,
  `@Component`, `@Transactional`, `ApplicationEventPublisher`) rather than
  being completely framework-free.
- `identity.adapter.out.security.JwtJwtTokenIssuerAdapter` has a duplicated
  `Jwt` prefix in its class name (naming quirk, not a boundary violation).

## Review Procedure

1. **Identify scope**: Clarify which module(s), package(s), files, or git diff
   are being reviewed. If inspecting a diff, run read-only `git status` /
   `git diff` first.
2. **Inspect code and boundaries**: Read the relevant `package-info.java` files,
   imports, class signatures, and tests. Do not rely on memory or file names alone.
3. **Run automated boundary check (when relevant)**: Execute
   `./mvnw test -Dtest=ModularityTests` to verify Spring Modulith rules directly
   when dependencies, packages, or module structure are involved.
4. **Evaluate against the checklist below**.
5. **Produce a structured report** (format at the end of this guide).

## Architectural Review Checklist

### 1. Spring Modulith Module Boundaries & Dependencies
- [ ] Every top-level module declares `@ApplicationModule` in `package-info.java`
      (and `sharedModules` on `OmnibusApplication` matches any `Type.OPEN` module).
- [ ] Cross-module imports only target `kernel` or an explicitly declared
      `@NamedInterface` package (e.g. `identity.event`).
- [ ] No module reaches into another module's `domain`, `application`, or
      `adapter` packages.
- [ ] No circular dependencies exist between modules (e.g. `identity` <->
      `notification`, or `kernel` -> any feature module).
- [ ] Cross-module events are plain `record` types carrying self-contained
      simple values (no domain entities, JPA entities, or internal enums leaked).
- [ ] Event listeners use `@ApplicationModuleListener` (transactional outbox
      semantics via `event_publication`) and do not call back into the publisher
      module for additional data.
- [ ] `ModularityTests` passes (and covers any newly added modules).
- [ ] If adding a new module or persisted event contract, Flyway migrations
      remain consistent with `ddl-auto: validate` and
      `spring.modulith.events.jdbc.schema-initialization.enabled: false`.

### 2. Hexagonal Architecture & Dependency Direction
- [ ] **Domain (`domain.model`, `domain.exception`, `domain.port.out`)** has no
      dependencies on Spring Framework, JPA/Hibernate, Redis, HTTP/Web, MapStruct,
      or `adapter.*` / `application.*` packages. (Lombok `@Getter` and `kernel`
      base domain exceptions are accepted existing conventions.)
- [ ] **Inbound adapters (`adapter.in.web`)** depend on `application.usecase.*`
      interfaces rather than concrete `application.service.*` classes.
- [ ] **Application (`application.usecase`, `application.service`,
      `application.factory`)** depends only on `domain.*`, `event.*`, and
      accepted Spring orchestration primitives (`@Service`, `@Component`,
      `@Transactional`, `ApplicationEventPublisher`)—never on `adapter.*`,
      HTTP/DTO types, JPA entities, or Spring Data repositories.
- [ ] **Outbound adapters (`adapter.out.*`)** implement `domain.port.out.*Port`
      where crossing a domain/module boundary, and isolate infrastructure types
      (JPA entities, repositories, Redis templates, JJWT, BCrypt) inside adapters.
- [ ] Persistence adapters translate between `*JpaEntity` and domain models using
      MapStruct mappers (`adapter.out.mapper`) rather than exposing JPA entities
      to `application` or `domain`.
- [ ] Ports are **not** introduced unnecessarily for intra-module collaborators
      that have no boundary to invert (consistent with `EmailNotifier`).
- [ ] `kernel` stays focused on shared cross-cutting infrastructure and does not
      accumulate module-specific business logic.

### 3. Responsibilities, Cycles & Structural Issues
- [ ] No misplaced responsibilities (e.g. business rules in controllers, DTO
      validation leaking domain invariants that belong in domain models, HTTP
      concerns in application services, email rendering/templates in `identity`).
- [ ] No circular dependencies between packages or classes within a module
      (e.g. mutually dependent services or `domain` importing `application`).
- [ ] Security/timing concerns remain intact where applicable (e.g. async email
      delivery via `@Async` in `notification` so HTTP endpoints avoid account
      enumeration timing leaks).
- [ ] New classes follow the module's existing package layout consistently.

### 4. SOLID Principles (Where Relevant)
- [ ] **Single Responsibility (SRP)**: Use cases, services, controllers, and
      adapters have one cohesive reason to change; flag god services or mixed
      concerns without proposing speculative splits.
- [ ] **Open/Closed (OCP)**: Extension points exist only where real variation
      exists (e.g. strategy/port/event), avoiding premature frameworks.
- [ ] **Liskov Substitution (LSP)**: Subtypes and adapter implementations honor
      the contracts, nullability, and exception semantics of their ports/base
      classes (e.g. `UserAccount` subclasses, repository port implementations).
- [ ] **Interface Segregation (ISP)**: Use-case and port interfaces stay narrow
      and focused on what callers actually need.
- [ ] **Dependency Inversion (DIP)**: High-level policy (`application`/`domain`)
      depends on port/use-case abstractions rather than concrete infrastructure
      implementations, applied pragmatically at real boundaries.

## Report Format

Present findings concisely using this structure:

1. **Summary**: Scope reviewed, overall status (`Compliant`, `Needs Attention`,
   or `Violations Found`), and `ModularityTests` result (if run).
2. **Findings** (grouped by severity: `Critical`, `Moderate`, `Minor`,
   `Observation`):
   - **Rule / Principle**: Which boundary, hexagonal rule, or SOLID principle applies.
   - **Location**: Affected file(s) and line range(s) with clickable links.
   - **Issue**: Concrete explanation backed by observed imports/code.
   - **Recommendation**: Minimal, incremental, actionable fix respecting existing
     conventions (no speculative abstractions or unapproved redesigns).
3. **What Looks Good**: Briefly call out well-aligned architectural decisions
   relevant to the reviewed scope.
4. **Open Questions / Approval Needed**: List any finding that would require a
   significant architectural change or user decision before acting.

If no violations are found, state that explicitly and note what was verified.
