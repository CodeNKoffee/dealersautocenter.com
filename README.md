# Dealership Inventory API
### Multi-Tenant Dealer & Vehicle Inventory — Modular Monolith
**Author:** Hatem Soliman | **Stack:** Java 17 · Spring Boot 3.2 · PostgreSQL 16

---

## Table of Contents
1. [Architecture Overview](#architecture-overview)
2. [Project Structure](#project-structure)
3. [Quick Start](#quick-start)
4. [API Reference](#api-reference)
5. [Security & Hardening](#security--hardening)
6. [CI/CD & Testing](#cicd--testing)
7. [Design Decisions](#design-decisions)
8. [Technical Q&A — Interview Preparation](#technical-qa--interview-preparation)
9. [License](#license)

---

## Architecture Overview

```
┌────────────────────────────────────────────────────────────────────┐
│                     Modular Monolith                               │
│                                                                    │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────────┐ │
│  │ dealer/      │  │ vehicle/     │  │ admin/                   │ │
│  │  api/        │  │  api/        │  │  api/                    │ │
│  │  application/│  │  application/│  └──────────────────────────┘ │
│  │  domain/     │  │  domain/     │                                │
│  │  infra/      │  │  infra/      │  ┌──────────────────────────┐ │
│  └──────────────┘  └──────────────┘  │ shared/                  │ │
│                                      │  tenant/   (TenantContext)│ │
│                                      │  security/ (JWT + Filter) │ │
│                                      │  exception/(GlobalHandler)│ │
│                                      │  web/      (WebConfig)    │ │
│                                      └──────────────────────────┘ │
└────────────────────────────────────────────────────────────────────┘
                              │
                     ┌────────▼────────┐
                     │   PostgreSQL 16  │
                     │  (Flyway schema) │
                     └─────────────────┘
```

### Layer Responsibilities

| Layer | Package | Responsibility |
|---|---|---|
| **API** | `*/api/` | HTTP in/out, request validation, HTTP status mapping |
| **Application** | `*/application/` | Use-cases, orchestration, DTOs, MapStruct mappers |
| **Domain** | `*/domain/` | Entities, enums, business rules (pure Java) |
| **Infrastructure** | `*/infrastructure/` | JPA repositories, JPA Specifications |
| **Shared** | `shared/` | Cross-cutting: tenant, security, exceptions |

---

## Project Structure

```
src/main/java/com/dealersauto/inventory/
├── DealershipApplication.java
├── dealer/
│   ├── api/
│   │   └── DealerController.java
│   ├── application/
│   │   ├── DealerService.java
│   │   └── dto/  (CreateDealerRequest, PatchDealerRequest, DealerResponse, DealerMapper)
│   ├── domain/
│   │   ├── Dealer.java
│   │   └── SubscriptionType.java
│   └── infrastructure/
│       └── DealerRepository.java
├── vehicle/
│   ├── api/
│   │   └── VehicleController.java
│   ├── application/
│   │   ├── VehicleService.java
│   │   └── dto/ (CreateVehicleRequest, PatchVehicleRequest, VehicleResponse,
│   │            VehicleFilterRequest, VehicleMapper)
│   ├── domain/
│   │   ├── Vehicle.java
│   │   └── VehicleStatus.java
│   └── infrastructure/
│       ├── VehicleRepository.java
│       └── VehicleSpecifications.java
├── admin/
│   └── api/
│       └── AdminController.java
└── shared/
    ├── tenant/
    │   └── TenantContext.java
    │   └── TenantInterceptor.java
    ├── security/
    │   ├── Role.java
    │   ├── JwtService.java
    │   ├── JwtAuthFilter.java
    │   ├── SecurityConfig.java
    │   └── AuthController.java  (demo token endpoint)
    ├── exception/
    │   ├── ResourceNotFoundException.java
    │   ├── CrossTenantAccessException.java
    │   ├── TenantRequiredException.java
    │   └── GlobalExceptionHandler.java
    └── web/
        ├── WebConfig.java
        └── OpenApiConfig.java
```

---

## Quick Start

### Prerequisites
- Java 17+, Maven 3.9+, Docker & Docker Compose

### Option A — Docker Compose (Recommended)

```bash
git clone <repo-url>
cd dealership-inventory

# Build & start PostgreSQL + the app
docker compose up --build

# API is available at http://localhost:8080
# Swagger UI: http://localhost:8080/swagger-ui.html
```

### Option B — Local (with a running PostgreSQL)

```bash
# Export connection details
export DB_URL=jdbc:postgresql://localhost:5432/dealership
export DB_USER=dealer_user
export DB_PASS=dealer_pass

mvn spring-boot:run
```

### Run Tests

```bash
mvn test                          # Unit + slice tests (H2 in-memory)
mvn verify                        # All tests including integration

> **Note on Java 23**: If running on JDK 23, the build automatically includes `-Dnet.bytebuddy.experimental=true` via the `maven-surefire-plugin` to ensure compatibility.
```

---

## API Reference

### Step 1 — Get a Token (Demo)

```bash
# TENANT_USER token
curl -s -X POST http://localhost:8080/auth/token \
  -H 'Content-Type: application/json' \
  -d '{"username":"alice","role":"TENANT_USER","tenantId":"tenant-001"}' \
  | jq -r .token

# GLOBAL_ADMIN token (no tenantId needed)
curl -s -X POST http://localhost:8080/auth/token \
  -H 'Content-Type: application/json' \
  -d '{"username":"admin","role":"GLOBAL_ADMIN"}' \
  | jq -r .token
```

Export the token:
```bash
export TOKEN="<paste token here>"
export TENANT="tenant-001"
```

---

### Dealers API

#### `POST /dealers` — Create a Dealer
```bash
curl -X POST http://localhost:8080/dealers \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Sunrise Auto",
    "email": "info@sunrise.com",
    "subscriptionType": "PREMIUM"
  }'
# → 201 Created + Location: /dealers/{uuid}
```

#### `GET /dealers/{id}` — Get Dealer by ID
```bash
curl http://localhost:8080/dealers/{id} \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT"
```

#### `GET /dealers` — List with Pagination & Sort
```bash
curl "http://localhost:8080/dealers?page=0&size=10&sort=name,asc" \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT"
```

#### `PATCH /dealers/{id}` — Partial Update
```bash
curl -X PATCH http://localhost:8080/dealers/{id} \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H "Content-Type: application/json" \
  -d '{"subscriptionType": "BASIC"}'
# Only non-null fields are updated (true PATCH semantics)
```

#### `DELETE /dealers/{id}` — Delete (cascades to vehicles)
```bash
curl -X DELETE http://localhost:8080/dealers/{id} \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT"
# → 204 No Content
```

---

### Vehicles API

#### `POST /vehicles` — Register a Vehicle
```bash
curl -X POST http://localhost:8080/vehicles \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT" \
  -H "Content-Type: application/json" \
  -d '{
    "dealerId": "<dealer-uuid>",
    "model": "Toyota Corolla 2024",
    "price": 24999.99,
    "status": "AVAILABLE"
  }'
```

#### `GET /vehicles` — Filtered + Paginated List
```bash
# All available vehicles under $50,000
curl "http://localhost:8080/vehicles?status=AVAILABLE&priceMax=50000&page=0&size=20" \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT"

# Vehicles of PREMIUM dealers only (still tenant-scoped)
curl "http://localhost:8080/vehicles?subscription=PREMIUM" \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT"

# Combined filters
curl "http://localhost:8080/vehicles?model=corolla&status=AVAILABLE&priceMin=10000&priceMax=40000&subscription=PREMIUM&sort=price,desc" \
  -H "Authorization: Bearer $TOKEN" \
  -H "X-Tenant-Id: $TENANT"
```

Supported query params:

| Param | Type | Description |
|---|---|---|
| `model` | string | Partial, case-insensitive match |
| `status` | `AVAILABLE` \| `SOLD` | Exact match |
| `priceMin` | decimal | Inclusive lower bound |
| `priceMax` | decimal | Inclusive upper bound |
| `subscription` | `PREMIUM` | Filters to vehicles of PREMIUM dealers |
| `page` | int | 0-based page number |
| `size` | int | Page size (default 20) |
| `sort` | string | e.g. `price,desc` or `model,asc` |

---

### Admin API (GLOBAL_ADMIN only)

#### `GET /admin/dealers/countBySubscription`

```bash
export ADMIN_TOKEN="<admin jwt>"

# Global count across ALL tenants
curl http://localhost:8080/admin/dealers/countBySubscription \
  -H "Authorization: Bearer $ADMIN_TOKEN"
# → { "BASIC": 120, "PREMIUM": 45 }

# Count scoped to a specific tenant
curl http://localhost:8080/admin/dealers/countBySubscription \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -H "X-Tenant-Id: tenant-001"
# → { "BASIC": 8, "PREMIUM": 3 }
```

> **Scope documentation:** Without `X-Tenant-Id`, returns a **global** count across all tenants. With `X-Tenant-Id`, returns counts scoped to that tenant only. This dual-mode design allows GLOBAL_ADMIN to inspect either the entire platform or a single tenant without switching tokens.

---

---
296: 
297: ## Security & Hardening
298: 
299: ### Tenant Spoofing Prevention
300: In a multi-tenant system, blindly trusting the `X-Tenant-Id` header is a critical vulnerability (IDOR). This project implements **strict tenant validation**:
301: - The `TenantInterceptor` extracts the `tenantId` claim from the authenticated JWT.
302: - It compares this claim against the `X-Tenant-Id` header.
303: - If they mismatch, the request is rejected with `403 Forbidden`.
304: - `GLOBAL_ADMIN` users are exempted from this check to allow cross-tenant analytics.
305: 
306: ### Data Isolation
307: All database queries are automatically scoped using JPA Specifications and the `TenantContext`. The `requireTenant()` method in services ensures that even if an attacker attempts to access an ID from another tenant, a `CrossTenantAccessException` is thrown.
308: 
309: ### Production Security
310: - **JWT Secrets**: Hardcoded fallback secrets have been removed. Production environments **must** provide a secure `JWT_SECRET` via environment variables.
311: - **Audit Readiness**: The system follows RFC 7807 for consistent error reporting.
312: 
313: ---
314: 
315: ## CI/CD & Testing
316: 
317: ### Automated Pipeline
318: The project includes a **GitHub Actions** CI/CD pipeline (`.github/workflows/maven.yml`):
319: - **Build**: Compiled with JDK 17.
320: - **Database**: Spins up a real **PostgreSQL 15** service container for integration tests.
321: - **Verification**: Runs `mvn clean verify` on every push to `main` or `master`.
322: 
323: ### Test Coverage
324: - **Unit Tests**: Business logic and mapping.
325: - **Slice Tests**: Controller logic with mocked dependencies (`@WebMvcTest`).
326: - **Total**: 22 passing tests covering happy paths, validation errors, and security constraints.
327: 
328: ---
329: 
330: ## Security & Tenant Isolation (Internal Details)

### Request Lifecycle

```
HTTP Request
     │
     ▼
TenantInterceptor.preHandle()
  ├─ path starts with /admin/ → skip mandatory header check
  ├─ X-Tenant-Id missing      → 400 Bad Request (immediate)
  └─ valid header              → TenantContext.setCurrentTenant(tenantId)
     │
     ▼
JwtAuthFilter (OncePerRequestFilter)
  ├─ No/invalid Bearer token  → SecurityContext stays empty → 401 on protected routes
  └─ Valid token               → Sets Authentication in SecurityContext
     │
     ▼
SecurityConfig URL rules
  ├─ /admin/** → requires ROLE_GLOBAL_ADMIN
  └─ /**       → requires authenticated
     │
     ▼
Controller → Service
  └─ Service ALWAYS passes TenantContext.getCurrentTenant()
     as a WHERE clause into every repository query
     │
     ▼
TenantInterceptor.afterCompletion()
  └─ TenantContext.clear()   ← prevents ThreadLocal leak
```

### Acceptance Check Matrix

| Scenario | Expected | How Enforced |
|---|---|---|
| Missing `X-Tenant-Id` | `400` | `TenantInterceptor.preHandle()` |
| Cross-tenant read | `403` | Service: `findById` + tenant comparison → `CrossTenantAccessException` |
| Cross-tenant write | `403` | Service: same pattern, never reaches repository |
| `subscription=PREMIUM` | Only PREMIUM dealers' vehicles, tenant-scoped | `VehicleSpecifications.withPremiumDealers()` + `forTenant()` |
| Admin count without `GLOBAL_ADMIN` | `403` | `SecurityConfig` URL rule + `@PreAuthorize` (double guard) |
| Expired JWT | `401` | `JwtAuthFilter` → `jwtService.isTokenValid()` |

---

## Design Decisions

### 1. Modular Monolith over Microservices
Each business module (`dealer`, `vehicle`, `admin`) is a self-contained package with its own layers but lives in a single deployable JAR. This gives clean separation without network latency, distributed transactions, or operational overhead. Modules communicate through direct Java calls (not REST) while maintaining clear boundaries.

### 2. ThreadLocal for Tenant Context
`TenantContext` uses a `ThreadLocal<String>` set by `TenantInterceptor`. This is idiomatic Spring MVC where each request runs on a single dedicated thread. The interceptor's `afterCompletion` always calls `TenantContext.clear()` to prevent leaks in thread pools. *(If the app ever moves to Project Reactor/WebFlux, this would need to change to `reactor.util.context.Context`.)*

### 3. JPA Specifications for Dynamic Filtering
`GET /vehicles` supports 5 independent filters. Using `JpaSpecificationExecutor` with composable `Specification` predicates avoids a combinatorial explosion of `findBy...` query methods. Every `Specification` is composed with `AND` and the tenant predicate is always first — making it impossible to accidentally issue an unscoped query.

### 4. PATCH with MapStruct `NullValuePropertyMappingStrategy.IGNORE`
True PATCH semantics: only fields present (non-null) in the JSON body are updated. MapStruct's `@BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)` handles this at compile time with zero runtime overhead.

### 5. Flyway for Schema Management
Schema is owned by Flyway (`V1__init.sql`). Hibernate's `ddl-auto` is set to `validate` — it verifies the entity model matches the DB schema but never mutates it. This is production-safe; accidental schema drops are impossible.

### 6. Tenant Isolation at Service Layer (not DB Row Security)
Tenant filtering is enforced in Java (service + specification) rather than PostgreSQL Row-Level Security (RLS). This is a deliberate trade-off: simpler to reason about, easier to test, no DB-specific SQL. RLS would be a valid enhancement for very high security requirements.

---

## Technical Q&A — Interview Preparation

---

### Q1: What is a Modular Monolith and how does this project implement it?

**A:** A Modular Monolith is a single deployable unit that enforces clear internal module boundaries — like microservices in terms of separation of concerns, but without network hops, distributed transactions, or operational complexity.

In this project:
- Each module (`dealer/`, `vehicle/`, `admin/`) owns its full vertical stack: API → Application → Domain → Infrastructure.
- Modules do NOT import each other's internal layers. The `vehicle` module depends on `DealerRepository` and `Dealer` domain classes only — it never calls `DealerService` directly.
- The `shared/` package contains cross-cutting concerns that all modules need (tenant, security, exceptions).
- The module boundaries are enforced by package discipline. In a more mature codebase, Java 9 modules (`module-info.java`) could enforce this at compile time.

---

### Q2: How does tenant isolation work? Walk me through the request lifecycle.

**A:** Tenant isolation is implemented in three layers:

1. **Header Extraction** (`TenantInterceptor`): The very first thing that runs is `TenantInterceptor.preHandle()`. It reads the `X-Tenant-Id` header. If absent (and not an `/admin/` path), it immediately writes a `400` response and returns `false` — the request never reaches the controller.

2. **ThreadLocal Storage** (`TenantContext`): The tenant ID is stored in a `ThreadLocal<String>`. This is thread-scoped, meaning concurrent requests on different threads each have their own independent tenant value with no risk of cross-contamination. `afterCompletion()` calls `TenantContext.clear()` to remove the value from the thread before it returns to the pool.

3. **Repository-level enforcement** (Service + Specifications): Every service method calls `requireTenant()` which reads from `TenantContext`. For read operations, all queries include `WHERE tenant_id = ?`. For cross-tenant scenarios (when the found entity's tenant ≠ caller's tenant), a `CrossTenantAccessException` (HTTP 403) is thrown. This means even if the interceptor were bypassed somehow, the service layer would still enforce isolation.

---

### Q3: Why use `ThreadLocal` and not pass the tenant as a parameter?

**A:** Both approaches are valid. The `ThreadLocal` approach is sometimes called "ambient context" — it's implicit rather than explicit. The trade-offs:

- **Pro ThreadLocal:** Clean method signatures. `getDealer(UUID id)` vs `getDealer(UUID id, String tenantId)` — the tenant doesn't pollute every method signature throughout the call chain.
- **Con ThreadLocal:** Implicit behaviour is harder to reason about. If you call a service method in a unit test without setting `TenantContext`, it throws `TenantRequiredException` — so tests must set up the context in `@BeforeEach`.
- **Virtual threads / Reactive:** `ThreadLocal` is problematic with Project Loom virtual threads if a task hops between carriers. The solution is Java 21's `ScopedValue`. For WebFlux/Reactor, you'd use `ReactorContext` instead. I documented this limitation in the code comments.

I chose `ThreadLocal` because it's idiomatic for Spring MVC + Tomcat/Jetty blocking thread model. If we moved to reactive, I'd refactor to `ScopedValue` or Reactor context.

---

### Q4: How does the `subscription=PREMIUM` filter work exactly?

**A:** When `?subscription=PREMIUM` is in the query string, `VehicleService.listVehicles()` adds `VehicleSpecifications.withPremiumDealers()` to the Specification chain:

```java
// VehicleSpecifications.withPremiumDealers()
(root, query, cb) -> {
    Join<Vehicle, Dealer> dealerJoin = root.join("dealer", JoinType.INNER);
    return cb.equal(dealerJoin.get("subscriptionType"), SubscriptionType.PREMIUM);
};
```

This generates SQL roughly like:
```sql
SELECT v.*
FROM vehicles v
INNER JOIN dealers d ON v.dealer_id = d.id
WHERE v.tenant_id = 'tenant-001'        -- forTenant() predicate
  AND d.subscription_type = 'PREMIUM'   -- withPremiumDealers() predicate
```

**Critically**, `forTenant()` is always composed first and ANDed with every other predicate. This means the PREMIUM filter is still fully tenant-scoped — it only returns PREMIUM dealers' vehicles within the caller's tenant.

---

### Q5: Explain the difference between `@Transactional` at class level vs method level.

**A:** In `DealerService`, the class is annotated with `@Transactional(readOnly = true)`. This means:
- All methods get a read-only transaction by default — good for `SELECT` operations, hints to the DB that no writes will occur, and allows connection pool optimisations.
- Methods that mutate data (`createDealer`, `patchDealer`, `deleteDealer`) are annotated with `@Transactional` (write transaction) at the method level, which overrides the class-level annotation.

This is the recommended pattern: fail-safe default of read-only, explicitly escalate when writes are needed.

---

### Q6: Why use MapStruct instead of writing manual mappers or using ModelMapper?

**A:**
- **Manual mappers:** Boilerplate. Error-prone when entities gain new fields (you forget to add the mapping).
- **ModelMapper / BeanUtils:** Reflection-based, resolved at runtime. Performance overhead. No compile-time safety.
- **MapStruct:** Annotation processor — generates plain Java code at compile time. Zero runtime overhead. If you add a field to `Dealer` and don't update the mapper, you get a **compile error** (with `unmappedTargetPolicy = ERROR`). The generated code is readable and debuggable.

---

### Q7: What is a JPA Specification and why use it for filtering?

**A:** `JpaSpecificationExecutor` is a Spring Data JPA interface that exposes `findAll(Specification<T>, Pageable)`. A `Specification<T>` is a functional interface that takes `(Root<T>, CriteriaQuery<?>, CriteriaBuilder)` and returns a `Predicate`.

Specifications are composable with `.and()`, `.or()`, `.not()`. This lets you build dynamic queries without:
- Writing N query methods for every filter combination.
- Using `@Query` with conditional JPQL (messy, not type-safe).
- Polluting the repository with business logic.

For `GET /vehicles` with 5 independent filters, that's 2^5 = 32 possible combinations. With Specifications, it's 5 clean predicates composed dynamically.

---

### Q8: Why is `@PreAuthorize("hasRole('GLOBAL_ADMIN')")` on the admin method if `SecurityConfig` already restricts `/admin/**`?

**A:** Defence-in-depth. Security layers should not rely on a single control:

1. URL-level (`SecurityConfig`): Catches requests before they reach the controller. This is the **primary** guard.
2. Method-level (`@PreAuthorize`): Catches cases where the URL rule could be accidentally removed, misconfigured, or bypassed by a future developer who adds a new URL pattern. This is the **backstop**.

Both layers need to agree for access to be granted. This is standard security practice: never rely on a single point of failure.

---

### Q9: What's the difference between `PUT` and `PATCH`? Why did you use `PATCH`?

**A:**
- **`PUT`** = full replacement. The client sends a complete representation. If a field is omitted, it's set to null/default. Idempotent.
- **`PATCH`** = partial update. Only the fields the client sends are updated. Missing fields remain unchanged. Not necessarily idempotent (though our implementation is).

This API uses `PATCH` because it's more practical for clients: to change only a dealer's `subscriptionType`, they shouldn't need to resend `name`, `email`, etc. MapStruct's `NullValuePropertyMappingStrategy.IGNORE` implements this correctly: only non-null fields in the patch request body are applied to the entity.

---

### Q10: How does pagination work? What does the response look like?

**A:** Pagination uses Spring Data's `Pageable` resolved from `?page=0&size=20&sort=name,asc`. The response is a `Page<T>`:

```json
{
  "content": [...],
  "pageable": {
    "pageNumber": 0,
    "pageSize": 20,
    "sort": { "sorted": true, "orders": [{"property": "name", "direction": "ASC"}] }
  },
  "totalElements": 145,
  "totalPages": 8,
  "last": false,
  "first": true,
  "numberOfElements": 20
}
```

`totalElements` comes from a `COUNT(*)` query that Spring Data runs automatically alongside the `SELECT` query. Hibernate batch-fetches associations to avoid N+1.

---

### Q11: How would you scale this for a production environment with thousands of tenants?

**A:**
1. **Database indexes:** Already in place — `idx_dealers_tenant_id`, `idx_vehicles_tenant_id` ensure `WHERE tenant_id = ?` is O(log n) via B-tree index.
2. **Connection pooling:** HikariCP configured with `maximum-pool-size: 20`.
3. **Caching:** Add Redis (e.g. Spring Cache `@Cacheable` on `getDealer`) for read-heavy paths. Invalidate on `PATCH`/`DELETE`.
4. **Schema-per-tenant or DB-per-tenant:** For extreme isolation requirements, use Flyway multi-tenancy or separate schemas. Would require dynamic datasource routing (Spring's `AbstractRoutingDataSource`).
5. **Read replicas:** Route `@Transactional(readOnly = true)` transactions to a replica.
6. **Event-driven:** For high-write scenarios, extract write paths to CQRS with an outbox pattern.

---

### Q12: What's the cascade delete behaviour when a dealer is deleted?

**A:** Two layers:

1. **Database level (PostgreSQL):** `REFERENCES dealers(id) ON DELETE CASCADE` in the Flyway migration. If a row in `dealers` is deleted directly via SQL, all related `vehicles` rows are automatically deleted by the DB engine.

2. **JPA/Application level:** `dealerRepository.delete(dealer)` — since `Vehicle` has `@ManyToOne(optional = false)` on the dealer FK and the DB cascade is defined in SQL (not in the JPA `@OneToMany`), the cascade is handled by the database. This is intentional: it's more reliable than JPA cascades (`CascadeType.REMOVE`) which can cause N+1 deletes for large collections.

---

### Q13: How do you prevent a vehicle from being assigned to a dealer in a different tenant?

**A:** In `VehicleService.createVehicle()`:

```java
Dealer dealer = dealerRepository.findById(request.dealerId())
    .orElseThrow(() -> new ResourceNotFoundException("Dealer not found: " + request.dealerId()));

if (!dealer.getTenantId().equals(tenantId)) {
    throw new CrossTenantAccessException("Dealer does not belong to your tenant.");
}
```

The check is: caller's tenant (from `TenantContext`) must equal the found dealer's tenant. Even if an attacker knows a UUID of a dealer in another tenant, this guard blocks the assignment and returns `403`.

---

### Q14: How is the admin count endpoint documented and how does the scope differ?

**A:** The endpoint `GET /admin/dealers/countBySubscription` has two modes:

| `X-Tenant-Id` header | Scope | Use Case |
|---|---|---|
| Absent | **Global** — counts all dealers across every tenant | Platform-wide analytics |
| Present | **Per-tenant** — counts only within that tenant | SLA auditing per customer |

Response format (same in both modes):
```json
{ "BASIC": 120, "PREMIUM": 45 }
```

Both modes require the `GLOBAL_ADMIN` role (JWT + `@PreAuthorize`). This design gives the admin flexibility without needing separate endpoints.

---

### Q15: What would you add if you had more time?

**A:**
1. **Integration tests with Testcontainers** — spin up a real PostgreSQL container for end-to-end tests.
2. **Optimistic locking** — add `@Version` to entities to prevent lost-update anomalies under concurrent PATCH requests.
3. **Audit trail** — Spring Data Envers or a custom `audit_log` table for every mutation.
4. **Rate limiting** — Bucket4j or Spring Cloud Gateway per-tenant rate limits.
5. **Metrics** — Micrometer + Prometheus for per-tenant request rates and latencies.
6. **Soft delete** — `deleted_at` timestamp instead of hard deletes; keep vehicle history.
7. **Event publishing** — `ApplicationEventPublisher` to emit `DealerCreatedEvent` / `VehicleSoldEvent` for downstream modules.
8. **Refresh tokens** — The demo auth controller issues only access tokens; production needs refresh token rotation.
9. **OpenAPI enum documentation** — Schema constraints for `subscriptionType` and `status` fields are already in place; could add validation annotations in line with RFC 9110.
10. **PostgreSQL Row-Level Security** — As an additional defence-in-depth measure at the database layer.

---

## Error Response Format

All errors follow a consistent RFC-7807-inspired structure:

```json
{
  "status": 403,
  "error": "Forbidden",
  "message": "Access to a resource belonging to a different tenant is not allowed.",
  "timestamp": "2024-04-01T12:00:00.000Z"
}
```

Validation errors include a `fieldErrors` map:
```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "timestamp": "2024-04-01T12:00:00.000Z",
  "fieldErrors": {
    "name": "must not be blank",
    "email": "must be a well-formed email address"
  }
}
```

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/dealership` | JDBC connection URL |
| `DB_USER` | `dealer_user` | Database username |
| `DB_PASS` | `dealer_pass` | Database password |
| `JWT_SECRET` | *(dev key)* | Base64 HMAC-SHA256 secret (min 256-bit) |

> **Production note:** Set `JWT_SECRET` via environment variable or secret manager (AWS Secrets Manager, Vault). Never commit it to source control.

---

---
622: 
623: ## License
624: This project is licensed under the MIT License. See the [LICENSE](../LICENSE) file for details.
625: 
626: ---
627: 
628: *Built with ❤️ by Hatem Soliman as part of a technical assessment for Dealers Autocenter.*
629: 

