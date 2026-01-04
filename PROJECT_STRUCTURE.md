# Project Structure

## Root
- `pom.xml` – Maven build, dependencies, JaCoCo rules.
- `Dockerfile`, `docker-compose.yml` – Container build and multi-service runtime (app + Postgres), env-driven secrets.
- `README.md` – Build/run instructions.
- `PROJECT_STRUCTURE.md` – This file.
- `Architecture.md` – API endpoints, flows, DB schema/relationships.
- `API-SPECIFICATION.yml` – OpenAPI/Postman-ready API contract.
- `TESTING_STRATEGY.md` – Test plan/approach.
- `TEST_REPORT.md` – Coverage summary.
- `ENV_SETUP.md`, `DOCKER_SETUP.md`, `QUICK_START_DOCKER.md` – Env and Docker guidance.
- `CHAT_HISTORY.md` – Conversation log.

## Source (src/main/java/com/payment/processor)
- `PaymentProcessorApplication.java` – Spring Boot entrypoint.
- `controller/` – REST endpoints (auth, payments).
- `service/` – Business logic/orchestration (orders, transactions, payments).
- `repository/` – Spring Data JPA repositories for entities.
- `entity/` – JPA entities and enums (orders, transactions).
- `dto/` – Request/response models with validation.
- `config/` – Authorize.Net config and app-level configuration beans.
- `security/` – JWT provider, auth filter, security chain.
- `integration/` – Authorize.Net client wrapper/adapter.
- `exception/` – Custom exceptions and global exception handler.

## Resources (src/main/resources)
- `application.properties`, `application-prod.properties` – Environment-specific config (env-var driven secrets).
- `static/`, `templates/` – Not used (available for web assets if needed).

## Tests (src/test/java/com/payment/processor)
- Mirrors main packages: controller, service, integration, security, exception.
- Uses JUnit 5 + Mockito + Spring test for unit/integration coverage.

## Build & Coverage
- JaCoCo enforces package-level line coverage ≥ 0.60.
- Spring Boot Maven plugin for packaging/running.
- Dockerized runtime with Postgres for local/CI parity.

