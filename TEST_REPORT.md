# Test Report

## Summary
- Command: `mvn clean test jacoco:report`
- JaCoCo bundle coverage: line **~74%** (551 / 736), method **~82%** (154 / 186), class **94%** (33 / 35) — line meets 60% gate.

## Coverage by Layer (select packages)
- `com.payment.processor.service`: Payment/Order/Transaction services — strong coverage on happy paths and state transitions; some branches remain untested (e.g., maskCardNumber failure path).
- `com.payment.processor.controller`: Auth/Payment controllers fully covered via web tests.
- `com.payment.processor.exception`: Global exception handling covered; validation/bad-credentials paths partially uncovered.
- `com.payment.processor.integration`: Authorize.Net client partially covered via mocked flows; error branches need more coverage.
- `com.payment.processor.entity`: Low coverage due to Lombok-generated equals/hashCode excluded from focus; business impact minimal.

## Notable Gaps / Next Steps
- Add negative-path tests for gateway error handling in `AuthorizeNetClient` and `PaymentService`.
- Cover `maskCardNumber` branch and additional validation error paths in `PaymentService`.
- Expand exception handler tests for constraint violations and bad credentials to raise branch/method coverage.

## Artifacts
- HTML: `target/site/jacoco/index.html`
- CSV: `target/site/jacoco/jacoco.csv`
- XML: `target/site/jacoco/jacoco.xml`

## Coverge Report
![img.png](img.png)
