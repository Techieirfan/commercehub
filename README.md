# CommerceHub — backend capstone

CommerceHub is an original Java 17 and Spring Boot commerce backend for Scaler's backend specialization. It uses one application with separate modules for accounts, catalog, cart, orders, payment simulation, and pickup locations.

## Reviewer quick start

**Prerequisites:** JDK 17 and Maven 3.9 or newer. Check `java -version` and `mvn -version`. The first Maven build needs internet access to download dependencies. The local demo does not require Docker, MySQL, Redis, API keys, an admin account, or AWS.

1. Extract the ZIP, open a terminal in the `commercehub` folder containing `pom.xml`, and build:

   ```sh
   mvn -B clean verify
   ```

2. After Maven reports `BUILD SUCCESS`, start the verified build in demo mode:

   ```sh
   java -jar target/commercehub-0.1.0-SNAPSHOT.jar --spring.profiles.active=demo --server.address=127.0.0.1 --server.port=8081
   ```

3. Leave that terminal running. In a browser, open:
   - [Health check](http://localhost:8081/actuator/health): look for `"status":"UP"`.
   - [Demo catalog](http://localhost:8081/api/products): expect three sample products as JSON. If you open it during startup, refresh after the demo seed finishes.

Use Ctrl+C in the running terminal to stop the demo. If port 8081 is already in use, choose another free port in the command and URLs. This is a **backend REST API**, not a storefront UI. The demo database is in memory and resets when the process stops.

### Optional local admin setup (macOS/Linux)

To enable admin operations on a local instance, choose a password and generate a private JWT secret before startup:

```bash
export COMMERCEHUB_ADMIN_EMAIL=admin@example.invalid
read -rs -p 'Local admin password: ' COMMERCEHUB_ADMIN_PASSWORD; echo
export COMMERCEHUB_ADMIN_PASSWORD
export COMMERCEHUB_JWT_SECRET="$(openssl rand -base64 32)"
mvn spring-boot:run
```

Verify [health on port 8080](http://localhost:8080/actuator/health). Use `POST /api/auth/login` for the admin and `POST /api/auth/signup` for customers. Send `Authorization: Bearer <token>` to private endpoints. Do not commit credentials. Preserve the same secret across restarts only if you intentionally want existing token signatures to remain valid for a persistent deployment.

## API overview

| Method | Path | Caller |
|---|---|---|
| POST | /api/auth/signup, /api/auth/login | Public |
| GET / POST | /api/auth/me, /api/auth/logout (respectively) | Customer/admin |
| PATCH | /api/auth/me | Authenticated account updates its display name |
| GET | /api/categories, /api/products, /api/products/{id} | Public |
| POST | /api/admin/categories, /api/admin/products | Admin |
| POST | /api/admin/products/{id}/restock?quantity=10 | Admin |
| DELETE | /api/admin/products/{id} | Admin |
| GET / POST | /api/addresses | Authenticated |
| GET | /api/addresses/cities | Authenticated |
| DELETE | /api/addresses/{id} | Owner |
| GET | /api/cart | Authenticated |
| PUT / DELETE | /api/cart/{productId} | Owner |
| POST / GET | /api/orders | Customer/admin |
| GET / DELETE | /api/orders/{id} | Owner |
| POST | /api/orders/{id}/pay, /api/orders/{id}/refund | Owner (simulated) |
| POST | /api/admin/pickup-points | Admin |
| GET | /api/pickup-points/nearby?latitude=17.44&longitude=78.38&radiusKm=5 | Public |

### Open a populated demo catalog

From the project root, run:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=demo '-Dspring-boot.run.arguments=--server.address=127.0.0.1 --server.port=8081'
```

Open [the demo product list](http://localhost:8081/api/products). It contains a fictitious USB-C cable, laptop stand, and grid notebook with stock available for checkout. The demo seed creates categories, products, and inventory in memory. It runs only with `demo` as the sole active profile and an in-memory H2 database. A fresh default startup has an empty catalog.

### Try the default local profile

Run `mvn -B test` from the project root. To try the API, start it with `mvn spring-boot:run`. In another terminal, run the following against a fresh local instance:

```bash
curl -fsS http://localhost:8080/actuator/health
curl -fsS http://localhost:8080/api/auth/signup \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@example.invalid","name":"Demo Customer","password":"local-demo-password"}'
curl -fsS http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"email":"demo@example.invalid","password":"local-demo-password"}'
```

Copy the `token` from the login response into `TOKEN` in the same terminal and run:

```bash
curl -fsS -X PATCH http://localhost:8080/api/auth/me \
  -H "Authorization: Bearer ${TOKEN}" \
  -H 'Content-Type: application/json' \
  -d '{"name":"Updated Demo Customer"}'
curl -fsS http://localhost:8080/api/auth/me -H "Authorization: Bearer ${TOKEN}"
```

Both profile responses should show the updated name. The default H2 data is reset when the app restarts.

### Checkout example

```http
POST /api/orders
Authorization: Bearer <customer-token>
Idempotency-Key: demo-checkout-001
Content-Type: application/json

{"items":[{"productId":1,"quantity":2}]}
```

A checkout reserves database stock in one transaction. A repeat with the same key and same items returns the existing order. A conflicting retry fails with 409. Cancellation restores stock for unpaid orders. Demo payment and refund update order state and payment records without contacting a payment provider or transferring money.

Order history supports optional `state`, `from`, and `before` filters. The timestamps are ISO-8601 instants. The start is inclusive and the end is exclusive. For example, an authenticated caller can request `/api/orders?state=PAID&from=2026-01-01T00:00:00Z&before=2027-01-01T00:00:00Z`. Results are scoped to the signing-in account and include page metadata.

After building the jar, the demo can also run without Maven:

```bash
java -jar target/commercehub-0.1.0-SNAPSHOT.jar --spring.profiles.active=demo --server.address=127.0.0.1 --server.port=8081
```

Unpaid orders expire after 30 minutes by default. A job checks once per minute, restores reserved stock, and records an `EXPIRED` event. Configure the durations with `app.orders.payment-timeout` and `app.orders.expiry-check-interval`.

### Optional MySQL and Redis

Create a private .env using .env.example and replace every placeholder. Generate the JWT secret with `openssl rand -base64 32`. Load your local environment variables in your shell, then run:

```bash
docker compose up -d
mvn spring-boot:run -Dspring-boot.run.profiles=mysql
```

The mysql profile uses MySQL plus Redis for product caching, TTL sessions and pickup-point GEO queries. It is a development profile. For production, replace Hibernate ddl-auto update with versioned migrations, use TLS, managed services and secret management.

## Design choices

- Java 17, Spring Boot 3.5.16, Spring MVC and constructor injection.
- DTO validation, centralized errors, JWT signature and expiry, BCrypt, account ownership.
- JPA inheritance, many-to-one, one-to-many, one-to-one, immutable order price snapshots, soft product archive.
- Deterministic inventory lock order, rollback, idempotency, repeat-safe cancellation and refunds.
- Pagination, allowlisted sorting, lazy loading, batch fetch size 3, explicit entity graph, cache eviction.
- Catalog sorting accepts comma-separated fields and directions, for example `/api/products?sort=price,name&direction=desc,asc`. A single direction applies to all listed fields. The API appends the ID as a tie-breaker unless it is already in the sort.
- Authentication cache uses TTL. Geo coordinates use an isolated sorted-set key.
- PaymentGateway interface, @Primary and @Qualifier; default demo adapter is deliberately local.

## Remaining milestones

The local H2 demo and Maven suite can be reproduced with the commands above. MySQL and Redis still need integration verification. Payment-provider sandboxes, subscriptions, payouts, webhooks, Kafka, pickup reservations, migrations, load testing, and AWS deployment remain open.

See [release verification](docs/RELEASE_VERIFICATION.md) and the [Scaler coverage register](docs/SCALER_COVERAGE.md). Never connect real financial APIs or store credentials in the source. A simulated receipt is not a real payment.

## AI assistance

The initial scaffold, implementation draft and test specifications were generated with ChatGPT/Codex assistance. Review each feature, execute tests and document your own modifications and outcomes. Follow Scaler's required academic declaration and cite AI assistance and external references.

## References

- [ScalerBackendProject](https://github.com/purusharthcodeshere/ScalerBackendProject) informed the technology comparison.
- [Woolf Scaler Capstone README](https://github.com/dembasiby/woolf-scaler-capstone/blob/main/README.md) is a comparison for domain boundaries and documentation. CommerceHub uses a modular monolith, a local H2 demo, and simulated payments. The reference architecture and code are separate.
