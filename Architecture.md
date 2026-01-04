# Architecture & APIs

## Overview
- Spring Boot layered stack: controller → service → repository; Authorize.Net client integration.
- Persistence: PostgreSQL by default across profiles; Docker maps host `5433` → container `5432`; optional H2 dev profile (`spring.profiles.active=h2`).
- Security: JWT via `/api/auth/login`; send `Authorization: Bearer <token>` for all `/api/payments/**` routes.
- Payment flows supported: one-step purchase, two-step authorize→capture/cancel, and refunds (full or partial).

## Runtime & Ports
- App: `http://localhost:8080`
- Database (Docker host): `localhost:5433` (container `5432`), credentials `paymentuser` / `paymentpass`, DB `paymentdb`.

## API Endpoints
- `POST /api/auth/login` — Issue JWT (demo accepts any credentials).
- `POST /api/payments/purchase` — One-step authorize+capture; 201 on success.
- `POST /api/payments/authorize` — Two-step auth only; 201 on success.
- `POST /api/payments/capture` — Capture a prior AUTH; 200 on success.
- `POST /api/payments/cancel` — Void/cancel an AUTH; 200 on success.
- `POST /api/payments/refund` — Refund a completed purchase/capture (full or partial); 200 on success.

## Flows Implemented
1) **Purchase (one-step)**
- Client sends `PaymentRequest` → service creates Order + PURCHASE transaction → gateway auth+capture → statuses set to COMPLETED.

2) **Two-step authorize/capture**
- Auth: client sends `PaymentRequest` → Order + AUTHORIZE transaction → gateway auth → statuses AUTHORIZED.
- Capture: client sends `CaptureRequest` with prior transactionId → CAPTURE transaction linked to Order → gateway capture → statuses COMPLETED.
- Cancel: client sends `CancelRequest` while AUTHORIZED → CANCEL transaction → gateway void → Order status CANCELLED.

3) **Refunds**
- Client sends `RefundRequest` with completed transactionId and optional amount → REFUND transaction linked to original → gateway refund → Order status PARTIALLY_REFUNDED or REFUNDED based on totals.

## DB Schema (JPA)
- `orders`
  - `id` UUID (PK), `order_number` unique, `customer_id` (username), `total_amount` (19,2), `currency`(3, default USD), `status` enum {PENDING, AUTHORIZED, COMPLETED, FAILED, CANCELLED, PARTIALLY_REFUNDED, REFUNDED}, `created_at`, `updated_at`.
- `transactions`
  - `id` UUID (PK), `order_id` FK→orders, `transaction_type` enum {PURCHASE, AUTHORIZE, CAPTURE, CANCEL, REFUND}, `status` enum {PENDING, AUTHORIZED, COMPLETED, CAPTURED, CANCELLED, FAILED}, `amount` (19,2), `currency`(3, default USD), `gateway_transaction_id`, `original_transaction_id` FK→transactions (for capture/refund links), `error_code`, `error_message`, `payment_method` (text/JSON), `created_at`, `updated_at`, `version` (optimistic lock).

## Entity Relationships
- Order 1..* Transaction (order holds list of transactions).
- Transaction (capture/refund) → optional original Transaction via `original_transaction_id` (links lifecycle steps).
- Order status is derived from transaction outcomes; transaction.status tracks individual gateway step results.
