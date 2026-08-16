# Financial & Inventory Management Platform - Frontend

A React (Vite) single-page app for the Spring Boot backend in the
sibling `finventory-backend` project. JWT-authenticated, role-aware
(STAFF/ADMIN/SUPER_ADMIN), multi-currency, with a live-updating
dashboard driven by the backend's WebSocket push.

## Structure

| File | Responsibility |
|---|---|
| `src/api.js` | The one place holding the JWT (in `sessionStorage`) and calling the backend REST API - including CSV upload (`FormData`) and CSV report download (Blob + throwaway `<a>` click). |
| `src/currency.js` | The one place that formats a money amount given its currency (`money(value, currency)`) and lists the currencies offered in dropdowns. Fixes a real earlier bug where every page hardcoded `currency: "USD"` regardless of the actual item/transaction's currency. |
| `src/hooks/useRealtimeUpdates.js` | Subscribes to the backend's `/topic/updates` STOMP feed; invokes a callback (typically "re-fetch my data") on every push. |
| `src/App.jsx` | Route table, top nav, auth guard, footer. |
| `src/pages/Login.jsx` | Username/password login. |
| `src/pages/Dashboard.jsx` | Stat cards, income/expense-by-category chart (recharts, per-currency selector), low-stock alerts, pending-approval count, recent activity - refreshes live on every WebSocket push. Money totals are rendered **per currency**, never summed together (matches the backend's `DashboardSummaryDto` shape). |
| `src/pages/Inventory.jsx` | Item list with edit/delete (soft)/restore (ADMIN/SUPER_ADMIN), CSV import, CSV report download, a "show deleted items" toggle. |
| `src/pages/InventoryDetail.jsx` | One item's detail, stock-movement form, movement history. |
| `src/pages/Transactions.jsx` | Transaction list with status badges, approve/reject (segregation of duties respected in the UI, enforced server-side regardless), void (with a mandatory reason), CSV import, CSV report download. |
| `src/pages/Users.jsx` | User account management - list, create (with role), enable/disable. SUPER_ADMIN only. |
| `src/pages/Account.jsx` | Every logged-in user's own account page - change password. |

## Editing/deleting - matches the backend's deliberate design

- **Inventory**: full edit and soft delete (with restore) - a deleted
  item is dimmed and marked "Deleted" rather than disappearing, and its
  history stays intact.
- **Transactions**: **no edit button anywhere in this UI, on purpose.**
  Only a "Void" action (APPROVED transactions only, requires a typed
  reason) - matching the backend's refusal to allow literal transaction
  edits, since that would break the audit trail. See the backend
  README's "Editing and deleting" section for the full reasoning.

## Multi-currency in the UI

Every create/edit form (inventory item, transaction) includes a
currency dropdown (`EUR`/`USD`/`GBP`/`CHF`/`JPY`). The dashboard's
stat cards and category chart are **grouped and labeled per currency** -
if your data spans multiple currencies, you'll see separate income/
expense/net cards for each, and a dropdown to switch which currency the
category chart shows, rather than one misleading combined number.

## Running it

```bash
npm install
cp .env.example .env   # adjust VITE_API_BASE if your backend isn't on
                        # the default http://localhost:8081/api
npm run dev
```

Default accounts (seeded by the backend on first run):
- `superadmin` / `ChangeMe!789`
- `admin` / `ChangeMe!123`
- `staff` / `ChangeMe!456`

Change these via **My Account** in the nav bar once logged in.

## Building for production

```bash
npm run build
```

## Verified before delivery

Unlike the backend (no Maven Central access in the environment this was
built in), this frontend's dependencies come from npm, which *was*
reachable - built and linted after every round of changes:
- `npm run build` - succeeds, clean
- `npm run lint` (oxlint) - 0 warnings, 0 errors (one real dead-code
  warning was caught and fixed in this round - an unused
  `activeSummary` variable left over from an earlier draft of the
  per-currency dashboard rewrite)

## Known gaps

- No automated test suite (no Vitest/Jest).
- No pagination on the transaction/inventory lists.
- The WebSocket reconnect logic is a fixed 5-second retry, not
  exponential backoff.
- The currency dropdown list (`EUR`/`USD`/`GBP`/`CHF`/`JPY`) is a fixed
  frontend list, not fetched from the backend - fine for this project's
  scope, would need to become dynamic (or at least configurable) for a
  deployment needing other currencies.
