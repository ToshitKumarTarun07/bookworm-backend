# Book Worm eBookstore Backend

Spring Boot 3 / Java 21 / PostgreSQL 16 backend for the Book Worm eCommerce platform, where customers browse, select and buy books. API contract: [`docs/openapi.yaml`](docs/openapi.yaml). All endpoints are under `/api/v1`.

## Architecture

```mermaid
flowchart LR
    Client[Web / mobile client] -->|HTTPS + JWT| API
    subgraph API[bookworm-backend - Spring Boot]
        direction TB
        Sec[Security filter: JWT] --> Ctl[Controllers]
        Ctl --> Svc[Services]
        Svc --> Repo[Repositories - Spring Data JPA]
        Svc --> GW[PaymentGateway interface]
        Svc --> Rec[RecommendationService interface]
        Job[Scheduled job: release unpaid orders]
    end
    Repo --> DB[(PostgreSQL 16 + Flyway)]
    GW --> Mock[Mock gateway]
```

Packages under `com.bookworm`: `config`, `security`, `common`, and one feature package per domain (`user`, `catalog`, `review`, `wishlist`, `cart`, `order`, `payment`, `shipment`, `recommendation`), each with controller / service / repository / entity / dto / mapper.

## Tech stack

Java 21, Spring Boot 3, Maven, Spring Web, Spring Data JPA, Spring Security (JWT via jjwt), Bean Validation, PostgreSQL 16 with Flyway, springdoc-openapi, MapStruct, Lombok, Actuator. Tests: JUnit 5, Mockito, Spring Boot Test, Testcontainers, JaCoCo.

## Prerequisites

- JDK 21 or newer
- PostgreSQL 16 (via Docker or native). Maven is not required; use the wrapper (`./mvnw`, or `mvnw.cmd` on Windows).

## Local setup

### Option A: Docker for PostgreSQL only

```bash
docker compose up -d postgres        # PostgreSQL 16 on :5432 (db/user/password: bookworm)
./mvnw spring-boot:run               # Flyway applies V1 (schema) and V2 (seed data)
```

### Option B: native PostgreSQL

```sql
CREATE USER bookworm WITH PASSWORD 'bookworm';
CREATE DATABASE bookworm OWNER bookworm;
```

```bash
psql -h localhost -U bookworm -d bookworm -c "select count(*) from books;"   # 30 after first start
./mvnw spring-boot:run
```

### Option C: everything in Docker

```bash
docker compose up --build            # app on :8080 plus PostgreSQL
```

(Docker files are provided but were not built in the environment this project was authored in.)

Startup checklist: `GET /actuator/health` is `UP`; Swagger UI loads at <http://localhost:8080/swagger-ui.html>; `select count(*) from books;` returns 30.

## Configuration

| Env var | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:postgresql://localhost:5432/bookworm` | JDBC URL |
| `DB_USERNAME` / `DB_PASSWORD` | `bookworm` / `bookworm` | DB credentials |
| `JWT_SECRET` | dev-only value | Set a 32+ character secret outside local use |

See [`.env.example`](.env.example). Tax rate, delivery charge and free-delivery threshold are configurable in `application.yml` (GST 12%, Rs 40, free above Rs 499).

Seed accounts: `demo@bookworm.com` / `Demo@1234` (customer, 200 gift points, one saved address) and `admin@bookworm.com` / `Admin@123`. Coupons: `WELCOME10`, `FLAT50`, `BIGREAD15`. Change these passwords before any shared deployment.

## Tests and coverage

```bash
./mvnw clean install          # runs all tests and writes the JaCoCo report
```

Open `target/site/jacoco/index.html`. Integration tests use Testcontainers PostgreSQL when Docker is available, otherwise an embedded PostgreSQL 16 binary. The last run had 56 tests passing and about 93.5% line coverage on service classes.

## API overview

Interactive docs: <http://localhost:8080/swagger-ui.html>. Full contract: [`docs/openapi.yaml`](docs/openapi.yaml). Manual testing: import [`docs/bookworm.insomnia.json`](docs/bookworm.insomnia.json) into Insomnia.

| Area | Endpoints | Access |
| --- | --- | --- |
| Auth / profile | `POST /auth/register`, `POST /auth/login`, `GET/PUT /users/me` | public / customer |
| Addresses | `GET/POST /users/me/addresses`, `PUT/DELETE /users/me/addresses/{id}` | customer |
| Gift points | `GET /users/me/gift-points` | customer |
| Categories | `GET /categories` | public |
| Books | `GET /books`, `GET /books/{id}`, `GET /books/{id}/related`, `GET /books/sections/bestsellers`, `GET /books/sections/new-launches` | public |
| Books (admin) | `POST /books`, `PUT/DELETE /books/{id}`, `PATCH /books/{id}/stock` | ADMIN |
| Authors / publishers | `GET /authors`, `GET /authors/{id}`, `GET /publishers`, `GET /publishers/{id}/books` | public |
| Reviews | `GET /books/{id}/reviews` (public), `POST /books/{id}/reviews` (customer) | mixed |
| Wishlist | `GET /wishlist`, `POST/DELETE /wishlist/{bookId}` | customer |
| Cart | `GET /cart`, `POST /cart/items`, `PATCH/DELETE /cart/items/{bookId}`, `POST/DELETE /cart/coupon` | customer |
| Orders | `POST /orders`, `GET /orders`, `GET /orders/{id}`, `POST /orders/{id}/cancel`, `POST /orders/{id}/buy-again` | customer |
| Payments | `POST /orders/{orderId}/payments`, `GET /orders/{orderId}/payments` | customer |
| Shipment | `GET /orders/{id}/shipment` | customer |
| Recommendations | `GET /recommendations` (bestsellers for guests and new users) | public |
| Health | `GET /actuator/health` | public |

Errors use one format: `{"timestamp","status","code","message","path","details"}`. Paginated lists return `{"content","page","size","totalElements","totalPages"}`.

## Sample customer journey (curl)

```bash
BASE=http://localhost:8080/api/v1

# 1. Register, then log in and keep the token
curl -s -X POST $BASE/auth/register -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"Secret@123","firstName":"Asha","lastName":"Rao"}'
TOKEN=$(curl -s -X POST $BASE/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"asha@example.com","password":"Secret@123"}' | sed -E 's/.*"accessToken":"([^"]+)".*/\1/')
AUTH="Authorization: Bearer $TOKEN"

# 2. Search books
curl -s "$BASE/books?q=minimalism&sort=price_asc"

# 3. Add a book to the cart (use ids from the search result), apply a coupon
curl -s -X POST $BASE/cart/items -H "$AUTH" -H 'Content-Type: application/json' -d '{"bookId":1,"quantity":2}'
curl -s -X POST $BASE/cart/coupon -H "$AUTH" -H 'Content-Type: application/json' -d '{"code":"WELCOME10"}'
curl -s $BASE/cart -H "$AUTH"

# 4. Save an address, then place the order with the returned address id
curl -s -X POST $BASE/users/me/addresses -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"firstName":"Asha","lastName":"Rao","line1":"12 MG Road","city":"Bengaluru","state":"Karnataka","pinCode":"560001","phone":"9876543210"}'
curl -s -X POST $BASE/orders -H "$AUTH" -H 'Content-Type: application/json' \
  -d '{"addressId":2,"giftPointsToRedeem":0}'

# 5. Pay by UPI (order id from the previous response)
curl -s -X POST $BASE/orders/1/payments -H "$AUTH" -H 'Idempotency-Key: pay-1' \
  -H 'Content-Type: application/json' -d '{"method":"UPI","upiId":"asha@okbank"}'

# 6. History, buy again, cancel (within 48 hours of placing)
curl -s $BASE/orders -H "$AUTH"
curl -s -X POST $BASE/orders/1/buy-again -H "$AUTH"
curl -s -X POST $BASE/orders/1/cancel -H "$AUTH"
```

The ids (`bookId`, `addressId`, order id) depend on your data, so take them from the previous responses. For a ready-made account use `demo@bookworm.com`, which already has an address. Payment test hooks in the mock gateway: card numbers ending `0002` and UPI ids starting `fail` are declined.

## Notable behaviour

- Checkout is one transaction: user row lock, then book rows locked in id order (`PESSIMISTIC_WRITE`), stock check, price/address snapshot, stock decrement. Gift points: 1 point = Rs 1, capped at 20% of order value and the balance.
- Payment goes through the `PaymentGateway` interface (mock implementation). Only a masked instrument is stored; CVV and full card numbers are never persisted. `Idempotency-Key` is supported. A declined payment keeps the order in `PENDING_PAYMENT` and returns HTTP 402 `PAYMENT_FAILED`. Success confirms the order, increments `copiesSold`, awards 1 point per Rs 100 and creates a shipment.
- Cancellation: owner only, within 48 h, not SHIPPED/DELIVERED. It restores stock, reverses gift points and refunds the payment. Unpaid orders are released after 30 min by a scheduled job.
- Recommendations sit behind `RecommendationService` so the rule-based implementation can be swapped for an ML model.
- Other users' orders and addresses return 404, not 403.

## Deployment

- `Dockerfile`: multi-stage build, non-root user, healthcheck on `/actuator/health`.
- `docker-compose.yml`: app plus PostgreSQL.
- `deploy/`: ConfigMap, Secret template, Deployment (readiness/liveness on `/actuator/health`), Service and Route for OpenShift (IBM ROKS, AWS ROSA). Fill in the Secret before applying.
- `.github/workflows/ci.yml`: build, test, JaCoCo report, Docker image build.

These deployment files have not been run against a real Docker daemon or cluster yet.

## How IBM Bob was used

Bob was used as a pair engineer across the whole build: analysing the wireframes into [`docs/requirements-analysis.md`](docs/requirements-analysis.md), writing the OpenAPI spec, scaffolding the project, Flyway schema and seed data, then the security, catalogue, reviews/wishlist, cart/pricing, checkout/payment/cancellation and recommendation features, plus tests and deployment files. Wireframe inconsistencies were resolved by explicit decisions rather than guessed, and some behaviours were corrected after test runs (for example the bestsellers fallback and the springdoc setting). See [`docs/bob-log.md`](docs/bob-log.md) for what was produced, how it was verified and what was changed.
