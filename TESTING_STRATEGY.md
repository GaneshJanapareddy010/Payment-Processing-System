# Testing Strategy

## Objectives
- Validate payment flows (purchase, authorize/capture/cancel, refund) and error handling without hitting real gateways.
- Guard regressions in controllers, services, exception handlers, and JPA mappings.
- Enforce minimum bundle line coverage of 60% (JaCoCo rule), focusing on business logic rather than Lombok-generated methods.

## Scope & Levels
- Unit: services and helpers with gateway/client calls mocked; DTO validation rules.
- Web layer: `@WebMvcTest` + MockMvc for `/api/auth/**` and `/api/payments/**` (authz, 401/400 paths, happy paths).
- Persistence: repository/JPA mapping sanity with H2 for `Order`/`Transaction` entities.
- Security: JWT filter/authz paths using `spring-security-test`.

## Test Design & Techniques
- Cover happy paths, validation failures, invalid state transitions, and gateway failure responses.
- Use builders/fixtures for DTOs and entities to minimize duplication.
- Mock external dependencies (Authorize.Net client) and time-based values where needed.
- Assertions: payload shape, status codes, state transitions, and side effects on entities/transactions.

## Environments & Data
- Local: `mvn clean test` with H2 in-memory DB; no external network calls.
- Test data seeded per test; isolated transactions; avoid shared state.

## Tooling
- JUnit 5, Mockito, Spring Boot Test, Spring Security Test, H2, JaCoCo (reports under `target/site/jacoco`).

## Metrics & Gates
- Line coverage ≥ 60% bundle (enforced by JaCoCo rule). Config excludes config/security/dto boilerplate.
- Track branch coverage trends; prioritize payment state transitions and exception paths.

## Execution Cadence
- Run `mvn clean test jacoco:report` locally before merge.
- Add/adjust tests alongside new endpoints, state transitions, or gateway behaviors.
