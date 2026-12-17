# Bob log

What IBM Bob produced for each part of the Book Worm backend, what was checked, and what was changed or decided by hand.

| Area | What Bob produced | Verified how | Corrections / decisions |
| --- | --- | --- | --- |
| Wireframe analysis | `docs/requirements-analysis.md`: entities, Mermaid ER diagram, features by screen, inferred rules, open questions | Read against the slides | Wireframes disagree with each other (cart totals 508 vs 580, formats and prices differ per slide, ~20 sidebar categories). Decisions recorded in the document: pricing rules govern totals, one set of formats/prices seeded, 19 categories seeded, returns/stores/up-sell out of scope |
| OpenAPI spec | `docs/openapi.yaml`, copied to `src/main/resources/static/openapi.yaml` | `OpenApiSpecTest` parses it; Swagger UI paths checked in a test | Payment options set to the four on the payment screen; no CVV field in any schema |
| Scaffold | `pom.xml`, package layout, `application.yml`, global exception handler, Swagger UI, `.env.example`, `docker-compose.yml` | `./mvnw clean install` | No Maven or Docker on the machine: Maven 3.9.9 was downloaded to `.tools/` and the wrapper generated. `.gitignore` could not be written by the file tool and was written from the shell |
| Data model | `V1__schema.sql`, entities, `V2__seed_data.sql` (19 categories, 10 authors, 4 publishers, 30 books, 3 coupons, admin + demo users) | Flyway runs on every integration test | Passwords hashed in SQL with pgcrypto `crypt(..., gen_salt('bf'))` |
| Security | BCrypt + JWT (60 min), roles, 401/403 in the error format | Integration tests: login ok, bad password, no token | `/recommendations` made public so guests get bestsellers |
| Catalogue | JPA Specification search, filters, sorts, detail, related, sections, admin CRUD | Integration tests | Bestsellers first returned a single book on a fresh DB (nothing sold in 30 days). Fixed by topping up from all-time `copiesSold` |
| Reviews / wishlist | Review rules, `409 DUPLICATE_REVIEW`, idempotent wishlist add | Tests | None |
| Cart / pricing | `PricingService` (GST 12%, free delivery above 499 else 40, coupons) | Unit test per rule | Cart wireframe totals did not reconcile; the stated rules were kept |
| Checkout / payment | Pessimistic-lock checkout, mock gateway behind `PaymentGateway`, idempotency key, gift points, shipment, cancellation, 30-min release job | Tests including out of stock, invalid card, cancel after 48 h with an injectable `Clock` | A declined payment is committed as FAILED (`noRollbackFor`) and returns HTTP 402 `PAYMENT_FAILED`. Other users' orders return 404, not 403 |
| History / buy again / recommendations | Paginated history, buy again with unavailable items reported, `RecommendationService` interface | Tests | None |
| Test run | 56 tests, 0 failures, about 93.5% line coverage on service classes (JaCoCo) | `./mvnw clean install` | Springdoc: `api-docs.enabled: false` broke the `/swagger-ui.html` redirect, so the setting was removed. MockMvc encodes URL templates, so tests use `.param(...)` |
| Tests without Docker | Embedded PostgreSQL 16 fallback in `AbstractIntegrationTest`; Testcontainers when Docker exists | Run locally | Integration tests named `*IntegrationTest` so Surefire picks them up |
| Packaging | `Dockerfile`, `docker-compose.yml`, `deploy/` manifests, GitHub Actions workflow, Insomnia collection (50 requests) | **Not run**: no Docker, cluster or Insomnia available | Verify before relying on them |

## Not done / not verified

- `spring-boot:run` against a standalone PostgreSQL (psql not installed here); tests ran against embedded PostgreSQL.
- Docker image build, Kubernetes/OpenShift manifests, GitHub Actions workflow, Insomnia import.
- ICA test-scenario agent output (`docs/test-scenarios.md`) was not available, so no scenario comparison was done.
