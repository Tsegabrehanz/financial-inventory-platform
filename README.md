# Financial & Inventory Management Platform

Full-stack project: `finventory-backend` (Spring Boot, JWT auth,
PostgreSQL, WebSocket push, CSV import/export, transaction approval +
void workflow, multi-currency) + `finventory-frontend` (React, live
dashboard with charts). See each subproject's own README for full
details, class responsibilities, and known caveats.

## Quick start

```bash
# Backend
cd finventory-backend
docker compose up --build
# -> http://localhost:8081

# Frontend (separate terminal)
cd finventory-frontend
npm install
cp .env.example .env
npm run dev
# -> http://localhost:5173
```

Log in with `superadmin` / `ChangeMe!789`, `admin` / `ChangeMe!123`, or
`staff` / `ChangeMe!456` - seeded automatically on the backend's first
run. Change these immediately via **My Account** once logged in.

## What this demonstrates

- JWT-secured REST API with three-tier role-based access control
  (STAFF/ADMIN/SUPER_ADMIN) via Spring Security
- Full CRUD on inventory (create/edit/soft-delete/restore), with
  financial transactions deliberately **not** offering literal
  edit/delete - a void-with-reason workflow instead, to protect the
  audit trail (matches BR-002 in the project's own SRS)
- **Multi-currency support done correctly**: every money total is
  reported per currency, never summed across currencies into a
  meaningless number
- **Transaction approval workflow with segregation of duties**: large
  transactions require sign-off from someone other than whoever
  recorded them - enforced server-side
- User account management (create, assign roles, enable/disable),
  restricted to SUPER_ADMIN, plus self-service password change for
  every role
- Bulk CSV import **and export** for inventory and transactions
- Real-time dashboard updates via WebSocket/STOMP push
- A React SPA with charts (recharts), live data refresh, role-aware UI

## Feature history (each round on top of the previous)

1. **Base**: inventory + transactions + JWT auth (STAFF/ADMIN) + real-time
   dashboard - **confirmed working by an actual deployment**.
2. **SUPER_ADMIN + user management**, **CSV import**, **footer**.
3. **Transaction approval workflow**: threshold, auto-approval,
   `PENDING_APPROVAL`/`APPROVED`/`REJECTED`, segregation of duties.
4. **Inventory edit/delete (soft)**, **transaction void workflow** (not
   literal edit - a deliberate design decision, explained in both
   READMEs), **multi-currency** (properly - per-currency totals, no
   fake conversion), **CSV export/reports**, **self-service change
   password**.

## Honesty notes (please read before relying on this)

- **Round 1 (base)**: confirmed working by your actual `docker compose
  up --build` deployment.
- **Rounds 2-4**: written and carefully reviewed (brace-balance checked
  across all 64 backend Java files; every `application.yml` edit
  re-verified with an actual YAML parser - a habit formed after a real
  mistake in round 2), but **not yet run through that same real
  deployment**. A second real mistake was caught and fixed in round 4
  (a malformed `@Value` annotation in `InventoryService`'s constructor -
  see the backend README's "Known caveats" for details). Please treat
  your next `docker compose up --build` as the real test.
- **Frontend**: npm *is* reachable in this environment, so it was
  actually built (`npm run build`) and linted (`npm run lint`, oxlint)
  after every round - all clean, zero warnings, zero errors (one real
  dead-code warning was caught and fixed in round 4).
