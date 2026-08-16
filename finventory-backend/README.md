# Financial & Inventory Management Platform - Backend

A Spring Boot backend for tracking inventory, recording financial
transactions, and surfacing real-time, multi-currency analytics.
JWT-secured (stateless), role-based access (STAFF/ADMIN/SUPER_ADMIN),
PostgreSQL persistence, WebSocket push for real-time dashboard updates,
CSV bulk import/export, transaction approval + void workflow with
segregation of duties, user management, and self-service password
changes.

## Why Spring Boot instead of Jakarta EE

An earlier project in this same conversation (a Jakarta EE ticketing
system) hit a real, reproducible WildFly bug: custom Jakarta Security
`IdentityStore`s failing WildFly's Elytron/JASPIC bridge with
`ELY01177: Authorization failed`, confirmed against a live deployment,
not a guess. Spring Security's JWT support is far more standard and
widely documented, so this project uses Spring Boot + Spring Security
instead - a deliberate choice to avoid re-fighting that same class of
integration fragility.

## Roles

| Role | Can do |
|---|---|
| `STAFF` | View inventory/transactions/analytics/reports, record stock movements, record transactions, change their own password. |
| `ADMIN` | Everything STAFF can do, plus create/edit/delete inventory items, bulk-import via CSV, approve/reject/void transactions. |
| `SUPER_ADMIN` | Everything ADMIN can do, plus user management (create accounts, assign roles, enable/disable logins). The only role that can create other `SUPER_ADMIN` accounts. |

Authentication: `POST /api/auth/login` with `{"username", "password"}`
returns a JWT plus the caller's user id (used by the frontend to know
"is this my own transaction", for approval-button UX only - the backend
enforces segregation of duties regardless). Every other endpoint
requires `Authorization: Bearer <token>`.

## Real-time updates

`RealtimeNotifier` pushes a lightweight event to `/topic/updates` over
STOMP/WebSocket (`/ws`, plain native WebSocket, no SockJS) after every
successful write. The socket carries **no business data** - the
frontend reacts to a push by re-fetching the relevant data through the
normal authenticated REST API.

## Multi-currency

`InventoryItem` and `FinancialTransaction` each carry a `currency` (ISO
4217 code, e.g. `EUR`, `USD`, `GBP`). There is **no automatic currency
conversion** - and deliberately so. Every money total this backend
reports (inventory value, 30-day income/expense/net, category
breakdown) is broken down **per currency** rather than summed together,
because summing amounts across different currencies without a real,
live exchange rate would produce a number that looks precise but means
nothing. See `CurrencySummaryDto`, `InventoryValueDto`, and
`FinancialTransactionRepository`'s Javadoc.

`app.currency.default` (env `APP_DEFAULT_CURRENCY`, default `EUR`) is
used whenever a create/import request omits a currency.

## Editing and deleting - what's allowed, and what isn't (on purpose)

- **Inventory items**: full edit (`PUT /api/inventory/{id}` - name,
  category, reorder threshold, unit price, currency; SKU and quantity
  are not editable this way - quantity only changes via a recorded
  `StockMovement`) and soft delete (`DELETE /api/inventory/{id}` sets
  `active=false`; `POST /api/inventory/{id}/reactivate` restores it).
  Deleting is soft, never physical, because `StockMovement`/
  `FinancialTransaction` rows can reference an item - a hard delete
  would either orphan those rows or force cascading deletes into
  financial history.
- **Financial transactions**: **no edit, no hard delete.** This is a
  deliberate design decision carried through this entire project (every
  README/Javadoc in this codebase says so) and matches BR-002 in this
  project's own SRS: *"Posted financial transactions shall not be
  directly deleted... Instead: Posted -> Reversed."* Allowing a literal
  edit of a posted amount would make the audit trail worthless. Instead:
  `POST /api/transactions/{id}/void` reverses an already-`APPROVED`
  transaction, with a mandatory reason, restricted to ADMIN/SUPER_ADMIN.
  A correction is a new, separate transaction - never an edit of the
  old one.
- **Users**: no delete, ever (see "User management" below).

## Approval workflow

Financial transactions at or above a configurable threshold
(`app.approval.threshold`, env `APP_APPROVAL_THRESHOLD`, default
`1000`) require explicit approval before they count toward dashboard
totals - matching BR-004 in this project's SRS.

- **Recording**: any STAFF/ADMIN/SUPER_ADMIN can record a transaction.
  Below the threshold, it's `APPROVED` immediately. At/above it, it
  starts `PENDING_APPROVAL`.
- **Deciding**: `POST /api/transactions/{id}/approve` or `/reject`
  (ADMIN/SUPER_ADMIN only). **Segregation of duties is enforced in
  `TransactionService`**: whoever recorded a transaction can never
  approve or reject it themselves, even if they hold ADMIN/SUPER_ADMIN -
  a real backend check, not just a hidden frontend button.
- **Voiding**: see "Editing and deleting" above.
- **Analytics**: `GET /api/analytics/dashboard` only sums `APPROVED`
  transactions per currency - `PENDING_APPROVAL`, `REJECTED`, and
  `VOIDED` transactions never distort the totals.

## User management

`SUPER_ADMIN`-only, via `UserController`:
- `GET /api/users` - list all accounts (never includes the password hash)
- `POST /api/users` - create an account with a username, password (min 8 chars), and role
- `PUT /api/users/{id}/status` - enable/disable a login

`PUT /api/users/me/password` is open to **every** authenticated role -
anyone can change their own password. There is deliberately no "reset
another user's password" or "delete user" endpoint: disabling (not
deleting) preserves the audit trail, since `StockMovement`/
`FinancialTransaction` rows reference the `User` who performed them;
and only the account owner can change their own password, so one admin
can never silently take over another's account.

## CSV import and export

**Import** (`ADMIN`/`SUPER_ADMIN`-only, via `ImportController`):
```
POST /api/import/inventory
  sku,name,category,quantityOnHand,reorderThreshold,unitPrice[,currency]

POST /api/import/transactions
  type,amount,category,description,relatedItemSku[,currency]
  (type is INCOME or EXPENSE; relatedItemSku may be blank)
```
The `currency` column is optional in both (backward-compatible with
5/6-column files from before multi-currency support was added) -
falls back to `app.currency.default` if omitted. Reports partial
success (`ImportResultDto`): a malformed row doesn't abort the whole
file, and every row's error is reported by row number.

**Export** (every authenticated role, via `ReportController`):
```
GET /api/reports/inventory.csv
GET /api/reports/transactions.csv
```
Returns a downloadable CSV (`Content-Disposition: attachment`) using
the same column format as import, so a report from one instance can be
re-imported into another. No PDF/Excel export - deliberately: this
project avoids introducing Maven dependencies (e.g. Apache POI, iText)
that can't be verified against Maven Central in the environment this
was built in (see "Known caveats").

No external CSV library dependency anywhere in this project -
`CsvUtil`/`CsvImportService`/`CsvExportService` are small,
dependency-free (not a full RFC 4180 implementation, but handles
quoted fields with embedded commas).

## Class / package responsibilities

### `domain` - entities, no business logic
`User`/`Role`, `InventoryItem` (optimistic locking via `@Version`,
`active` flag for soft delete, `currency`, `isLowStock()`),
`MovementType`, `StockMovement` (immutable audit row), `TransactionType`,
`TransactionStatus` (`PENDING_APPROVAL`/`APPROVED`/`REJECTED`/`VOIDED`),
`FinancialTransaction` (immutable except its status/approval/void
fields, which transition through a small audited state machine - see
its own Javadoc for the full "what's immutable vs. not, and why").

### `repository` - Spring Data JPA, plain data access
`UserRepository`, `InventoryItemRepository` (active-scoped queries),
`StockMovementRepository`, `FinancialTransactionRepository` (per-currency
analytics aggregation, pending-approval query).

### `security`
| Class | Responsibility |
|---|---|
| `JwtService` | Issues/validates JWTs (HMAC-SHA256), encodes username + role. |
| `UserDetailsServiceImpl` | Bridges `User` entities to Spring Security's `UserDetails`. |
| `JwtAuthFilter` | Runs once per request; populates the security context if the JWT is valid. |

### `config`
`SecurityConfig` (stateless filter chain, CORS, `@EnableMethodSecurity`
for `@PreAuthorize`), `WebSocketConfig` (STOMP broker), `DataSeeder`
(creates default `superadmin`/`admin`/`staff` accounts on first run).

### `service` - business rules
| Class | Responsibility |
|---|---|
| `InventoryService` | Item creation/edit/soft-delete/reactivation, stock movement recording (always paired with the quantity update, in one transaction; rejects movements that would drive quantity negative or touch a deactivated item). |
| `TransactionService` | Records transactions (per-currency, auto-approved below threshold), and their full lifecycle: approval (segregation of duties enforced), rejection, and voiding. |
| `AnalyticsService` | Builds the dashboard summary DTO, all money totals broken down per currency. |
| `UserManagementService` | Account creation, enabling/disabling, and self-service password change. No delete, no reset-another-user's-password. |
| `CsvImportService` | Bulk-creates inventory items or transactions from an uploaded CSV, delegating each row to `InventoryService`/`TransactionService`. Continues past bad rows. |
| `CsvExportService` | Generates downloadable CSV reports - the read-side counterpart to `CsvImportService`. |
| `CurrentUserService` | Resolves "who is calling" from Spring Security's context into a `User` entity. |

### `web` + `web.dto`
`AuthController`, `InventoryController` (incl. edit/delete/reactivate),
`TransactionController` (incl. `/pending`, `/approve`, `/reject`,
`/void`), `AnalyticsController`, `UserController` (incl. `/me/password`,
open to all roles), `ImportController`, `ReportController`,
`GlobalExceptionHandler` (maps every domain exception to the right HTTP
status code). DTOs keep JPA entities from ever being serialized
directly to clients.

### `ws`
`RealtimeNotifier` - the one place that publishes to `/topic/updates`.

## First login

On first startup with an empty database, `DataSeeder` creates:
- `superadmin` / `ChangeMe!789` (SUPER_ADMIN)
- `admin` / `ChangeMe!123` (ADMIN)
- `staff` / `ChangeMe!456` (STAFF)

**Change these immediately** in any real deployment - use `PUT
/api/users/me/password` once logged in.

## Build & run

Requires JDK 17+, Maven, Docker (recommended path below).

```bash
docker compose up --build
```

Backend on `http://localhost:8081`, Postgres on host port `5433` (to
avoid clashing with any local Postgres already on 5432).

Manually:

```bash
export DB_HOST=localhost DB_PORT=5433 DB_NAME=finventory \
       DB_USERNAME=finventory_app DB_PASSWORD=CHANGE_ME \
       APP_JWT_SECRET=$(openssl rand -base64 32)
mvn spring-boot:run
```

## Known caveats

- **Confirmed-working base, unverified additions.** The original
  base (inventory + transactions + JWT auth + real-time dashboard) was
  confirmed working by an actual `docker compose up --build` deployment
  earlier in this project's history. **Every feature added since then -
  Super Admin/user management, CSV import, the approval workflow, and
  this round's edit/delete/void/multi-currency/CSV-export/change-password
  additions - has not been through that same real deployment.** All were
  written and carefully reviewed (brace-balance checked across all 64
  Java files; every `application.yml` edit was re-verified with an
  actual YAML parser, a habit formed after a real mistake earlier in
  this project - a duplicate top-level `spring:` key that silently
  discarded the datasource config). Please treat your next `docker
  compose up --build` as the real test.
- **A real mistake caught and fixed in this round**: an early draft of
  `InventoryService`'s constructor wrote a Spring `@Value` annotation as
  if it were a Java type (`org.springframework.beans.factory.annotation.Value("...")
  String defaultCurrency` instead of `@Value("...") String defaultCurrency`) -
  a genuine compile error, caught by rereading the constructor
  immediately after writing it rather than assuming it was correct.
- **Schema management**: `ddl-auto: update` is convenient for first
  run/demo; switch to `validate` + a real migration tool (Flyway) before
  treating this as production-ready. This round added several new
  columns (`inventory_item.active`, `inventory_item.currency`,
  `financial_transaction.currency`, `voided_by`, `voided_at`,
  `void_reason`) - if you're upgrading an existing database rather than
  starting fresh, `update` should add them automatically, but a fresh
  database (`docker compose down -v` first) is the safer test.
- **`ADJUSTMENT` movements accept a signed delta** (positive or
  negative) while `IN`/`OUT` require a positive magnitude with direction
  implied by the type.
- **No refresh-token flow**: JWTs simply expire (default 120 minutes)
  and require a fresh login.
- **CSV import/export is a minimal, dependency-free implementation** -
  not a full RFC 4180 CSV parser/writer, and no PDF/Excel report format.
  Acceptable for this project's own data; would need a real library
  (Apache Commons CSV, Apache POI) for more demanding real-world use.
- **No currency conversion, anywhere** - by design, not by omission.
  See "Multi-currency" above.
