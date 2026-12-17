# Implement Spring Boot API for Book Worm eCommerce

Branch: `feature/api-implementation`

## Summary

Backend for the Book Worm eBookstore: Spring Boot 3 / Java 21 / PostgreSQL 16 with Flyway, JWT security, and an OpenAPI contract at `docs/openapi.yaml`. All endpoints are under `/api/v1`.

## What is included

- **Accounts**: register, login (JWT, 60 min), profile, saved addresses, gift points balance and ledger. Roles CUSTOMER and ADMIN.
- **Catalogue**: search (title/author/description), filters (category, author, publisher, language, format, price), sorts, book detail with average rating and estimated delivery date (skips Sundays), related books, bestsellers (last 30 days, topped up from all-time sales), new launches, categories with counts, authors, publishers. Admin CRUD and stock update.
- **Reviews and wishlist**: rating 1-5, comment up to 100 characters, one review per user per book (`409 DUPLICATE_REVIEW`); idempotent wishlist add.
- **Cart and pricing**: quantity 1-10 (0 removes), stock check, `PricingService` (GST 12%, delivery Rs 40 free above Rs 499, percentage/flat coupons with minimum order, expiry and active flag). Errors `COUPON_INVALID`, `COUPON_EXPIRED`, `MIN_ORDER_NOT_MET`.
- **Checkout and payment**: one transaction with pessimistic row locks, price and address snapshots, gift point redemption (max 20% of order value), `409 OUT_OF_STOCK`. Payment through a `PaymentGateway` interface (mock), CREDIT_CARD / DEBIT_CARD / UPI / WALLET, Luhn and expiry validation, masked instrument only, `Idempotency-Key`. Success confirms the order, awards gift points and creates a shipment.
- **Cancellation**: owner only, within 48 h, not shipped; restores stock, reverses gift points, refunds payment. Unpaid orders are released after 30 min by a scheduled job.
- **History, buy again, recommendations**: paginated history, buy again reports unavailable items, `RecommendationService` interface (rule-based implementation, swappable).
- **Infrastructure**: Dockerfile, docker-compose, OpenShift manifests in `deploy/`, GitHub Actions workflow, Insomnia collection.

## Design decisions to review

- Other users' orders and addresses return 404 rather than 403, so existence is not leaked.
- A declined payment is stored as FAILED, the order stays `PENDING_PAYMENT`, and the API returns HTTP 402 `PAYMENT_FAILED`.
- Wireframe inconsistencies (cart totals, formats and prices, category count) are resolved in `docs/requirements-analysis.md`. The pricing rules, not the wireframe totals, govern.
- Returns, stores and up-sell/cross-sell are out of scope.
- Seed data includes known credentials (`admin@bookworm.com`, `demo@bookworm.com`) for local use only.

## How to test

```bash
./mvnw clean install                 # 56 tests; JaCoCo report in target/site/jacoco/index.html
docker compose up -d postgres
./mvnw spring-boot:run
```

Then open <http://localhost:8080/swagger-ui.html>, or import `docs/bookworm.insomnia.json` into Insomnia (log in first; the token is saved automatically). Sample curl journey is in `README.md`.

Integration tests cover the full journey (register, login, search, cart, coupon, order, UPI payment, confirmation, history, buy again, cancel) plus out of stock, invalid coupon, cancellation after 48 h (injectable `Clock`), invalid card, another user's order, and an over-long review.

## Not verified

- Docker image build, `deploy/` manifests, GitHub Actions workflow and Insomnia import were not run (no Docker, cluster or Insomnia in the authoring environment). Integration tests ran on embedded PostgreSQL 16, not Testcontainers.
- `spring-boot:run` against a standalone PostgreSQL was not run.
- No ICA-generated test scenarios were compared.
