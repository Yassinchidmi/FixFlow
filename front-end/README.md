# FixFlow console

Vue 3 single-page console built with Vite, Vue Router, Pinia, Axios, and Element Plus. The five route views are sign-in, customer booking, dispatcher board, ticket detail, and exception queue.

## Install and run

```powershell
npm.cmd install
npm.cmd run dev
```

The Vite dev server is at `http://localhost:5173`. It proxies `/api` calls to the Spring Cloud Gateway at `http://localhost:7000`. Start the backend first using the root README. To build the static production bundle, run `npm.cmd run build`; Vite writes it to `dist/`.

## Frontend integration

`src/api/http.js` attaches the persisted JWT and unwraps the common response envelope. `src/api/fixflow.js` defines gateway paths. `src/stores/auth.js` handles sign-in, sign-out, and account identity; `src/router.js` applies route role rules. Backend authorization remains authoritative.

The sign-in demo chips autofill a seeded account. The booking flow loads appliances, prices, certified candidates, and time slots from the gateway; submitting creates a real ticket request. Dispatch, ticket lifecycle, exception, cache, and config controls call corresponding backend operations.

The global design tokens and breakpoints are in `src/assets/style.css`. On small screens the sidebar becomes a mobile navigation bar and wide operational tables use card presentations.

## Current verification

The production build and nine browser workflows passed on 3 December 2026. Six viewport widths include 320px and landscape. Run npm run test:ui for the main suite and node tests/verify-admin.cjs for statements, settlement and maintenance dialogs. Use fresh backend data before the full suite.

The profile dropdown exposes Statements & administration. Accounts see only their invoices; technician statements show assigned jobs. Registration, address creation, demo credit, appliance creation, rescheduling and stock receipts all call the backend.
