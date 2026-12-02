# Requirements-to-implementation checklist

This matrix combines the supplied project scope, the architecture course task brief, and the user's master instruction. A source-code location shows where to review the implementation. Runtime behavior remains marked pending until the local smoke scenarios in `testing.md` are completed.

| Requirement | Implementation evidence | Current status |
| --- | --- | --- |
| Java 21, Maven, compatible Spring versions | root `pom.xml`; version rationale in `README.md` | Implemented; backend package passed |
| Six backend modules and independent services | root `pom.xml`; `service-common`, customer, technician, parts, ticket, gateway applications | Implemented; backend package passed |
| H2 without external MySQL/Redis | service `application.yml` files; `docs/data-and-seed.md` | Implemented; runtime pending |
| Customer registration/login, JWT, roles, addresses/appliances | `service-customer` APIs and services; gateway JWT filter | Implemented; auth/API test pending |
| Technician profiles, zone/certification match, slot uniqueness and lock expiry | `service-technician` schema, mapper, and service | Implemented; two-instance lock test pending |
| Parts catalogue, cache, stock protection and reservations | `service-parts` schema, service, and controller | Implemented; reserve/release integration test pending |
| Booking, quote preview, idempotency, payment hold, compensation | `service-ticket` `TicketService` and Feign clients | Implemented; end-to-end saga test pending |
| Ticket lifecycle, approval threshold, cancellation, invoice, SLA, warranty/rework | `service-ticket` `TicketService`, invoice/event models | Implemented; full workflow test pending |
| Nacos discovery/config, Feign, gateway, load balancing, Sentinel fallback | service configuration, gateway routes/security filter, ticket config/probes | Implemented in source; local governance test pending |
| Required five views | `front-end/src/pages/SignIn.vue`, `Booking.vue`, `DispatchBoard.vue`, `TicketDetail.vue`, `ExceptionQueue.vue` | Implemented; production build passed; visual inspection pending |
| Real API integration and protected routes | `front-end/src/api/fixflow.js`, `http.js`, Pinia auth store and router | Implemented; authenticated workflow test pending |
| Responsive desktop/tablet/mobile layouts | `front-end/src/assets/style.css` and responsive card/table variants | Implemented in CSS; browser inspection pending |
| Windows build/start scripts | `scripts/` | Implemented; script smoke check pending |
| Backend/frontend READMEs, architecture, API, seed, demo, testing docs | root `README.md`, `front-end/README.md`, `docs/` | Implemented; revise from runtime evidence |
| 10–12 slide review deck | planned in deliverables | Not yet created |
| 5–8 minute demo recording | storyboard in `docs/demo-scenario.md` | Not yet recorded |

## Known architecture clarifications

- Java 21 is the user's explicit instruction and supersedes the JDK 17 baseline in the supplied documents. The aligned Boot 3.5.0 / Cloud 2025.0.0 / SCA 2025.0.0.0 family is documented with official compatibility links.
- The technician H2 database is a local file because the project requires two local technician instances to share unique slot locks. Other service-owned databases remain H2 in-memory.
- Simulated payment holds/capture and invoices make the workflow demonstrable without connecting a bank or billing provider.
