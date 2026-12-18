# payments-idempotency-poc

![Java](https://img.shields.io/badge/Java-21-1F2937?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-1F2937?style=flat-square&logo=springboot&logoColor=6DB33F)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-Retry%20%2B%20DLQ-1F2937?style=flat-square&logo=rabbitmq&logoColor=FF6600)
![MongoDB](https://img.shields.io/badge/MongoDB-Unique%20Index-1F2937?style=flat-square&logo=mongodb&logoColor=47A248)
![License: MIT](https://img.shields.io/badge/License-MIT-1F2937?style=flat-square)

Focused proof of concept demonstrating **idempotent, event-driven payment processing** using **Java 21**, **Spring Boot**, **Hexagonal Architecture (Ports & Adapters)**, **MongoDB**, and **RabbitMQ** (with exponential backoff retry and Dead-Letter Queue).

## Flow & Key Decisions

```mermaid
flowchart LR
    Client["Client (Web / Mobile)"] -- "POST /api/v1/payments (Idempotency-Key + X-Correlation-Id)" --> Web["PaymentController"]
    Web --> Svc["PaymentService (Domain)"]
    Svc -- "atomic insert()" --> Mongo["MongoDB (unique index: idempotencyKey)"]
    Svc -- "publish event" --> Ex["RabbitMQ payments.exchange"]
    Ex --> Q["payments.requested.queue"]
    Q --> L["PaymentRabbitListener"]
    L -- "retry exhausted / non-retryable" --> DLQ["payments.requested.dlq"]
    L --> Svc
    Client -. "GET /api/v1/payments/{id} (bounded polling)" .-> Web
```

- **Atomic unique index instead of `if (!exists) insert()`:** Two concurrent requests with the same `Idempotency-Key` can both pass a read check and double-publish. `MongoPaymentRepositoryAdapter` calls `insert()` directly so MongoDB's `@Indexed(unique = true)` rejects the race atomically, returning the existing record (`200 OK`, `idempotentReplay: true`) without publishing a second event.
- **`Idempotency-Key` vs. `X-Correlation-Id`:** Kept separate on purpose. `Idempotency-Key` guarantees single execution across client retries; `X-Correlation-Id` propagates via SLF4J MDC and RabbitMQ headers to trace a single request across logs and consumers.
- **Idempotent consumer guard:** RabbitMQ provides at-least-once delivery. If a message for a terminal payment (`AUTHORIZED` or `FAILED`) is redelivered, `PaymentService.process()` returns immediately without calling the gateway again.
- **Retry with backoff vs. DLQ:** Transient failures retry up to 3 times (`1s -> 2s -> 4s`) with `default-requeue-rejected: false`. Permanent failures (`NonRetryablePaymentException`, e.g. unsupported currency) throw `AmqpRejectAndDontRequeueException` immediately so they skip retries and go straight to `payments.requested.dlq`.
- **Bounded polling endpoint:** `POST /api/v1/payments` responds `202 Accepted` on first submission and exposes `GET /api/v1/payments/{id}` for clients that poll with a capped attempt limit and timeout instead of maintaining persistent WebSocket/push connections.
- **Pure Hexagonal domain:** Everything under `domain/` has zero Spring, MongoDB, or RabbitMQ imports; beans are wired in `adapter/config/DomainWiringConfig`.

> **Production note (intentional PoC simplification):** `insert()` and `publishRequested()` run sequentially. In production, pair this with the **Transactional Outbox** pattern (or MongoDB Change Streams) so a crash between persistence and broker publish cannot drop an event. Also validate payload fingerprint equality on idempotent replay if clients might accidentally reuse a key with a different amount.

## Architecture

```text
src/main/java/dev/lessing/payments/
├── domain/                         # Pure Java (no framework annotations)
│   ├── model/                      # Payment, PaymentStatus, PaymentSubmissionResult
│   ├── port/in/                    # SubmitPaymentUseCase, ProcessPaymentUseCase, GetPaymentStatusUseCase
│   ├── port/out/                   # PaymentRepositoryPort, PaymentEventPublisherPort, PaymentGatewayPort
│   ├── service/                    # PaymentService
│   └── exception/                  # DuplicatePaymentException, NonRetryablePaymentException
└── adapter/
    ├── in/web/                     # REST controller, DTOs, ApiExceptionHandler
    ├── in/messaging/               # PaymentRabbitListener (MDC + DLQ routing)
    ├── out/persistence/            # PaymentDocument, SpringData repo, Mongo adapter
    ├── out/messaging/              # RabbitConfig (exchange/queue/DLX/DLQ), publisher
    ├── out/gateway/                # SimulatedPaymentGatewayAdapter
    └── config/                     # DomainWiringConfig
```

## Quick Start

```bash
# Run unit tests (no Docker required)
./mvnw test

# Start MongoDB + RabbitMQ (management UI at http://localhost:15672, guest/guest)
docker compose up -d

# Run the application
./mvnw spring-boot:run
```

### Example Requests

```bash
# 1. Submit payment (returns 202 Accepted)
curl -i -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: order-1001" \
  -H "X-Correlation-Id: trace-abc-123" \
  -d '{"amountCents": 4990, "currency": "BRL"}'

# 2. Replay with the same Idempotency-Key (returns 200 OK, idempotentReplay: true, no duplicate event)
curl -i -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: order-1001" \
  -H "X-Correlation-Id: trace-abc-999" \
  -d '{"amountCents": 4990, "currency": "BRL"}'

# 3. Poll status
curl http://localhost:8080/api/v1/payments/<payment-id>

# 4. Trigger non-retryable failure -> routed straight to payments.requested.dlq
curl -i -X POST http://localhost:8080/api/v1/payments \
  -H "Content-Type: application/json" \
  -H "Idempotency-Key: order-1002" \
  -d '{"amountCents": 1000, "currency": "XXX"}'
```

## License

MIT
