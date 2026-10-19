---
name: test-engineering
description: >-
  Creates, updates, and verifies unit, integration, and Spring Modulith tests
  for Omnibus API using JUnit 5, Mockito, AssertJ, and Spring Boot Test. Use
  this skill when the user asks to write tests, improve coverage, add regression
  tests, test a new feature or bug fix, or verify module boundaries.
---

# Test Engineering

Write and maintain focused, behavior-driven tests that follow the repository's
exact testing conventions.

## Repository Testing Conventions

- **Stack**: JUnit 5, Mockito (`@ExtendWith(MockitoExtension.class)` only when
  mocks are needed), AssertJ (sole assertion library), Spring Boot Test,
  Spring Modulith Test, Testcontainers (`OmnibusApplicationTests`).
- **Package layout**: Mirror `src/main/java` under `src/test/java` package for
  package (`identity/`, `kernel/`, `notification/`).
- **Real domain objects, not mocks**: Construct `Customer`, `Staff`, and
  `UserToken` through `IdentityFixtures` (in `br.com.leao.gabriel.omnibus.identity`)
  rather than mocking domain entities or duplicating builders by hand.
- **Mock boundaries only**: Use `@Mock` for ports (`*Port`), repositories,
  `ApplicationEventPublisher`, and external collaborators. Verify saved state
  with `ArgumentCaptor` and assert absence of side effects on failure paths
  with `verifyNoInteractions` / `never()`.
- **Naming & structure**:
  - `@DisplayName("Should ...")` on every test with a matching `shouldXxx`
    method name.
  - `// given`, `// when`, `// then` blocks (`// when / then` for
    `assertThatThrownBy`).
  - Field order: constants, `@Mock` fields, system under test instantiated in
    `@BeforeEach`, test methods, private helper methods at the bottom.
- **High-signal coverage**:
  - Use `@ParameterizedTest` with `@EnumSource` / `@CsvSource` for rules across
    all enum values (`UserStatus`, `TokenType`, `StaffRole`, etc.).
  - Test both sides of every boundary (e.g., attempt limits, cooldown windows,
    token expiration, age limits).
  - Test security properties explicitly (password hashing, anti-enumeration
    identical responses, invalid/forged JWTs, purpose-claim mismatches).
  - Pin rule-bearing annotations with lightweight reflection tests when relevant
    (`@Transactional(noRollbackFor = ...)`, `@PreAuthorize`, `@Valid`, `@Async`).
- **Spring Modulith & integration tests**:
  - Run `ModularityTests` (`ApplicationModules.of(OmnibusApplication.class).verify()`)
    whenever modules, packages, events, or cross-module imports change.
  - Keep unit tests free of Spring context and Docker where Hexagonal
    Architecture allows. Only `OmnibusApplicationTests` starts the full
    context against Testcontainers PostgreSQL (`postgres:16-alpine`).
- **Formatting**: Tests are checked by Spotless (Google Java Format) and
  Checkstyle (`google_checks.xml`).

## Rules and Restrictions

- **Never** weaken, delete, or skip assertions just to make a failing test pass.
  When a test fails, determine whether the production rule or the test is wrong
  and report it clearly.
- Follow the Red → Green → Refactor loop for new behavior and bug fixes when
  working test-first.
- Reuse existing fixtures (`IdentityFixtures`) and add shared builders there
  rather than duplicating setup logic.
- Do not modify unrelated production code or tests.

## Execution and Reporting

1. Inspect the target production class(es), sibling tests, and shared fixtures
   first.
2. Identify business rules, edge cases, failure paths, side-effect absence, and
   annotations to cover.
3. Implement or update the test class(es) matching existing style.
4. Run the relevant commands:
   - Single class: `./mvnw test -Dtest=ClassNameTest`
   - Group: `./mvnw test -Dtest='*ServiceTest'`
   - Module boundaries: `./mvnw test -Dtest=ModularityTests`
   - Full suite: `./mvnw test` (note: requires Docker for
     `OmnibusApplicationTests`; report clearly if unavailable)
   - Style check when needed: `./mvnw spotless:check`
5. Report **actual** command results (tests run, passed, failed, skipped, or
   blocked by environment). Never claim tests passed without running them.
