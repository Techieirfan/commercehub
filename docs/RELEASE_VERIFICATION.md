# CommerceHub local release evidence

- Version `0.1.0-SNAPSHOT`, Spring Boot 3.5.16, Java 17 compilation target. The verified local run used Maven 3.10.0 and JDK 24.0.1.
- `mvn -B clean verify` built the executable jar and passed 15 tests on H2, with no failures, errors, or skips. The GitHub Actions workflow targets Temurin 17 and will run after the source is hosted.

| Test class | Passed | Main evidence |
|---|---:|---|
| CommerceHubIntegrationTest | 9 | Sessions, checkout replay, inventory shortage, ownership, concurrency, expiry, cancellation, demo payment/refund, and catalog cache eviction |
| HttpSecurityTest | 5 | Validation and access, profile updates, catalog multi-sort, and account-scoped order history filters |
| DemoCatalogTest | 1 | Demo data is public in the demo profile and repeated seeding preserves existing stock |

The packaged jar passed a separate loopback HTTP smoke run covering health, seeded products, signup/login, cart update and read, checkout, idempotent replay, order-state filtering, and cancellation. The smoke run waited for catalog seeding to finish before asserting the product list.

## Model and access summary

| Table | Relationship |
|---|---|
| `accounts` | Unique email. Accounts can own addresses, cart lines and orders. |
| `addresses` | Many addresses to one account. |
| `categories` | Unique slug. Each category can have an optional parent category. |
| `products` | Many products to one category, unique SKU. |
| `product_images` | Many images to one product. |
| `inventory` | A unique product foreign key. The creation flow writes one inventory row per product. |
| `cart_lines` | Many lines to one account and one product, with one line per account/product pair. |
| `purchase_orders` | Many orders to one customer, with one order per customer/idempotency key. |
| `order_items` | Many items to one order and one product. |
| `order_events` | Many state events to one order. |
| `payments` | Zero or one simulated payment row per order. |
| `pickup_points` | Independent location rows. |

Each table uses an inherited generated ID. Guests can read catalog and nearby pickup data. Authenticated accounts manage their own profile, addresses, cart, and orders. Admin routes manage products, inventory, categories, and pickup points.

## Evidence limits

The verified results apply to the local H2 build. MySQL, Redis, provider sandbox flows, Kafka, AWS deployment, dedicated pickup bookings, and benchmark measurements require separate evidence. See [the Scaler coverage register](SCALER_COVERAGE.md) for assessment gaps. The comparison repositories are cited in the README, and the work retains its AI assistance acknowledgment.
