# Order Management System: Monolith to Microservices

A backend for a small e-commerce flow (products, stock, orders), built in two stages:

1. **Modular monolith** with clean module boundaries and a full test suite (done).
2. **Microservices**: extracting the modules into independent services one by one using the Strangler Fig approach (in progress).

This repository documents the whole journey: how the monolith was designed, what has to change when it is split, and why.

## Status

| Stage | What | Status |
|---|---|---|
| Monolith | Product, Inventory, Order modules + 37 tests | Done (tag `monolith-v1`) |
| Phase 1 | Extract Product service | Planned |
| Phase 2 | Extract Inventory service | Planned |
| Phase 3 | Extract Order service + Saga | Planned |
| Phase 4 | API Gateway | Planned |
| Phase 5 | Resilience (timeout, retry, circuit breaker) | Planned |
| Phase 6 | Docker Compose, observability | Planned |

## Architecture

### Stage 1: Modular monolith (current code in this repo)

```text
Client (Postman)
      |
Spring Boot app (one process)
  |-- Product module
  |-- Inventory module
  |-- Order module  (uses Product and Inventory through service interfaces only)
      |
PostgreSQL (one database)
```

Request flow in every module:
`Controller -> Service (interface) -> ServiceImpl -> Repository -> Database`

### Stage 2: Microservices (target)

```text
Client
  |
API Gateway
  |-- product-service   -> product_db
  |-- inventory-service -> inventory_db
  |-- order-service     -> order_db   (Saga: reserve stock, confirm or compensate)
```

## What changes when splitting

| Monolith | Microservices |
|---|---|
| One app, one database | One app and one database per service |
| Direct method calls between modules | REST calls over the network |
| One `@Transactional` covers a whole order | Saga with compensation (release stock if the order fails) |
| One config file | Config per service |
| Failures stay in-process | Timeouts, retries and circuit breaker needed |

## Tech stack

Java 21, Spring Boot 3.5, Spring Data JPA (Hibernate), PostgreSQL, Flyway, Bean Validation, JUnit 5, Mockito, MockMvc, ArchUnit.

Planned for the microservices stage: Spring Cloud Gateway, Resilience4j, RestClient/OpenFeign, Docker Compose.

## Monolith features

| Module | What it does |
|---|---|
| Product | Create, list (paginated), get, update, soft delete |
| Inventory | View stock, add stock, reserve and release (atomic, never negative) |
| Order | Place, get, list (filter by customer), cancel with stock restore |

## Key design decisions

- **Server-side pricing:** the price is read from the catalog; any client-sent price is ignored.
- **Price snapshot:** every order item stores the price at purchase time, so later price changes do not affect old orders.
- **No overselling:** stock reservation is one atomic SQL update (`... where available_quantity >= :qty`), so parallel requests cannot take the same last item.
- **All-or-nothing orders:** placing and cancelling run in one transaction; if any item fails, everything rolls back.
- **State rule:** a cancelled order cannot be cancelled twice, so stock is restored only once.
- **Soft delete for products**, so old orders keep a valid reference.
- **Module boundaries:** no JPA relation or foreign key across modules (only `productId`), and modules talk only through service interfaces. This is what makes extraction into services possible. ArchUnit tests enforce it.
- **Consistent error JSON:** `timestamp, status, code, message, path, fieldErrors`.
- **Schema only through Flyway** (`ddl-auto=validate`).

## Project structure

```text
src/main/java/com/practice/demo/
|-- controller/    REST endpoints
|-- service/       service interfaces (module contracts)
|-- serviceImpl/   business logic and transactions
|-- repository/    Spring Data JPA repositories
|-- entity/        JPA entities
|-- dto/           request and response records
|-- mapper/        entity <-> DTO mapping
|-- exception/     custom exceptions and global error handler
`-- config/        JPA auditing config
src/main/resources/db/migration/   Flyway SQL (V1 product, V2 inventory, V3 orders)
src/test/java/                     unit, controller, integration, architecture tests
```

## Run locally

Requirements: Java 21, Maven, PostgreSQL.

1. Create a database named `oms_db`.
2. Copy `.env.example` to `.env` and set your database user and password.
3. Start the app: run `DemoApplication` from your IDE, or run `./mvnw spring-boot:run`.
4. Flyway creates the tables on startup. The API is available at `http://localhost:8080/api/v1`.

`.env` is git-ignored, so credentials never reach the repository.

## API

| Method | Path | Purpose |
|---|---|---|
| POST | `/products` | Create product |
| GET | `/products`, `/products/{id}` | List / detail |
| PUT | `/products/{id}` | Update |
| DELETE | `/products/{id}` | Soft delete |
| GET | `/inventory/{productId}` | View stock |
| POST | `/inventory/{productId}/add` | Add stock |
| POST | `/orders` | Place order |
| GET | `/orders`, `/orders/{id}` | List (filter: `customerName`) / detail |
| POST | `/orders/{id}/cancel` | Cancel order, stock returns |

Example: place an order

```json
POST /api/v1/orders
{
  "customerName": "Anuj",
  "items": [ { "productId": 1, "quantity": 2 } ]
}
```

## Tests

Run `./mvnw test` (PostgreSQL must be running for the integration tests). 37 tests in total:

- Service unit tests (Mockito)
- Controller tests (MockMvc)
- Integration tests: 10 parallel orders on a stock of 5 (exactly 5 succeed), rollback of a multi-item order, parallel cancels restoring stock only once
- Architecture tests (ArchUnit) for module boundary rules

## Roadmap

- [x] Modular monolith with tests
- [ ] Product service
- [ ] Inventory service
- [ ] Order service with Saga (orchestration)
- [ ] API Gateway
- [ ] Resilience4j (timeout, retry, circuit breaker)
- [ ] Idempotency key for stock reservation (safe retries)
- [ ] Docker Compose for the whole system
- [ ] Authentication (JWT)

## Lessons learned

Will be updated after each phase (problems faced, trade-offs, what I would do differently).

## Author

Anuj Maurya, [GitHub](https://github.com/Anujmaurya6)
