---
name: javadoc-maintenance
description: >-
  Creates and updates accurate Javadoc comments across Omnibus API following the
  repository's existing documentation language and style. Use this skill when
  adding or changing public APIs, interfaces, ports, records, package-info.java
  files, or important contracts, or when checking for outdated Javadocs after
  implementation changes.
---

# Javadoc Maintenance

Keep Javadocs accurate, concise, and aligned with actual code behavior.

## Repository Documentation Conventions

- **Language**: **British English**, matching existing Javadocs and
  `package-info.java` files (e.g. `initialise`, `organised`, `categorises`,
  `authorises`, `recognise`). Do not rewrite untouched files just to normalize
  spelling, and keep intentionally localized end-user strings (such as Portuguese
  email copy) as-is.
- **Module and package docs**: Each top-level module and exposed
  `@NamedInterface` package has a `package-info.java` explaining its
  responsibility, boundary, and communication rules.
- **Concise contracts**: Existing Javadocs explain *why* a contract or design
  choice exists (e.g., anti-enumeration semantics, why a class has no port, why
  an event carries plain strings) rather than restating method names.
- **Tooling note**: Spotless is configured with `formatJavadoc: false`, while
  Checkstyle uses `google_checks.xml` during `./mvnw checkstyle:check` /
  `./mvnw verify`.

## What to Document

Prioritise:
- `package-info.java` for modules and `@NamedInterface` packages.
- Public classes, enums, and `record` types (especially events in `*.event`).
- Inbound use-case interfaces (`application.usecase.*UseCase`) and outbound port
  interfaces (`domain.port.out.*Port`).
- Public methods whose contracts, invariants, security properties, or side
  effects matter to callers (e.g., controllers, domain factories/transitions,
  application services, adapters).

## Tag Usage

- `@param` for parameters whose meaning, format, or nullability is not obvious
  (match existing style on public APIs and keep descriptions consistent with the
  signature).
- `@return` for non-void methods explaining what is returned (including HTTP
  status semantics on controllers or empty `Optional` conditions).
- `@throws` for meaningful domain, validation, or framework exceptions callers
  should expect.
- Use `{@code ...}` and `{@link ...}` where helpful; ensure every `{@link}`
  resolves cleanly.

## Rules and Restrictions

- **Never** invent behavior, guarantees, or invariants not supported by the code.
- **Never** add redundant comments that merely echo a method or field name
  (e.g., "Gets the name").
- **Never** alter executable code when performing Javadoc-only maintenance.
- Update outdated Javadocs whenever signatures, return values, exceptions, or
  behavior change.
- Limit edits to the scope requested or files changed in the current task.

## Verification

1. Read the full implementation and callers of every symbol being documented.
2. Check parameter names, return types, exceptions, and `{@link}` targets
   against the actual code.
3. Run `./mvnw checkstyle:check` (or `./mvnw compile` if checking Javadoc
   references/annotations) when Javadocs are edited and report the result.
4. Summarize which files were updated and call out any unclear behavior found
   instead of guessing in documentation.
