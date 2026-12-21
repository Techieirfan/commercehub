# Scaler concept coverage register

The list is derived from the visible Day 304 assignment titles. It maps topics to an original application, rather than treating every exercise as a production feature. The titles of Q11–35 do not establish their individual requirements, so detailed prompts must be reviewed before asserting coverage. "Draft" means source exists; validation is still needed. "Planned" is not implemented. "Workflow" is development practice rather than a runtime feature.

| Question(s) | Assignment topic | CommerceHub application | Status |
|---|---|---|---|
| 1, 4 | Dependency injection, @Qualifier, @Primary | PaymentGateway and demo adapter | Draft |
| 2 | MVC | REST controllers, services, JPA entities | Draft |
| 3 | Create/delete order | Checkout and cancellation | Draft |
| 5–7 | Validation, path/body, required and optional query parameters | Auth, product, cart and order DTOs; paging | Draft |
| 8–9 | FakeStore integration | Add an outbound catalog adapter, HTTP errors and sandbox deletion test | Planned |
| 10 | Controller advice / exceptions | ApiErrors, ApiException | Draft |
| 11–35 | Generic class exercise titles (class4 through class14) | Read actual problem statements and update this register before sign-off | Pending review |
| 36 | Login API | AuthController, AuthService | Draft |
| 37 | Add/update user | Signup and authenticated display-name updates. The HTTP test verifies persistence, input validation, and account isolation. | Verified on H2 |
| 38 | Protected APIs | SecurityConfig, JWT session and ownership | Draft |
| 39 | Cart operations | CartService | Draft |
| 40–41 | LinkedIn/Amazon protected external APIs | Token-aware HTTP adapter pattern; use test endpoints only | Planned |
| 42–46 | Entity relations, ratings, group membership, employee/email | JPA cardinalities; planned seller ratings and seller/team membership | Mixed |
| 47–48 | Product deletion/category operations | Soft archive and category hierarchy | Draft |
| 49 | Auth database flow | Account repository and BCrypt | Draft |
| 50 | Booking DB | Order stock reservation now has automatic expiry and release. Dedicated pickup bookings and their assessment-specific requirements remain open. | Partial, local stock lifecycle |
| 51–54 | Table creation, purchase/bank/publication relations | Base entity and join relationships; seller payout account and supplier attribution planned | Mixed |
| 55–56 | Product relations, lazy/eager | Product, Category, Inventory, ProductImage; entity graph and batch fetching | Draft |
| 57–58 | Entity optimization, address relationships | Catalog optimized detail query; distinct customer cities; batching | Draft |
| 59–60 | Create/cancel order with inventory | H2 integration tests cover competing checkouts, simultaneous retries with one idempotency key, shortage, cancellation, and stock restoration. MySQL lock behavior still needs verification. | Verified on H2 |
| 61–65 | Razorpay UPI/refund/callback/subscriptions/payout | Provider sandbox adapter and reconciliation plan; local refund demo exists | Mixed |
| 66–69 | Stripe link/session/subscription/webhook | Sandbox adapter, signature verification and deduplication | Planned |
| 70–78 | Clone, commit, branch, merge, conflicted merge, stage/restore, reset, pull, rebase, reflog | Local Git workflow on disposable exercise branch; document history and CI | Workflow |
| 79–82 | Pagination, product search, page metadata, multi-sort | Slice for products, Page for orders, and allowlisted multi-field sorting with an ID tie-breaker. Catalog API tests verify mixed directions, two pages, and invalid sort rejection. | Catalog multi-sort verified with H2 |
| 83 | Search across multiple fields & time window | Catalog name/SKU search and account-scoped order history filters with optional state, inclusive start, and exclusive end. The assessment's exact reservations criteria remain open. | CommerceHub API behavior verified on H2 |
| 84 | Popular product retrieval using hash/set | Trending product index and details cache | Planned |
| 85 | Signup and cache-aside profiles | Signup persists safely; sanitized cache profile planned | Mixed |
| 86 | JWT token with Redis | TTL session mapping, signed token validation and logout | Draft |
| 87 | Influencer cache threshold | Popular seller threshold and Redis hash | Planned |
| 88 | Nearby destinations through Redis GEO | PickupService, RedisGeoIndex and local Haversine fallback | Draft |

## Verification rule

Mark a row implemented only when it is represented in source, with reproducible behavior tested. For Q11–35 read each prompt and map its specific concept, then add a relevant test or explain why the concept is outside the domain. Do not imply that all 88 assignments or the report are completed before the register and tests are complete.
