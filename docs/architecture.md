# Architecture and implementation decisions

## Deployment view

```mermaid
flowchart LR
  Browser[Vue 3 console :5173] -->|JWT bearer token| Gateway[Spring Cloud Gateway :7000]
  Gateway --> Customer[service-customer :8071]
  Gateway --> Tech[service-technician :8072 / :8073]
  Gateway --> Parts[service-parts :8074]
  Gateway --> Ticket[service-ticket :8091]
  Ticket -->|OpenFeign + LoadBalancer| Customer
  Ticket -->|OpenFeign + LoadBalancer| Tech
  Ticket -->|OpenFeign| Parts
  Customer -. discovery .-> Nacos[Nacos :8848]
  Tech -. discovery .-> Nacos
  Parts -. discovery + config .-> Nacos
  Ticket -. discovery + Sentinel rules .-> Nacos
  Gateway -. discovery .-> Nacos
```

`service-common` is a Java library shared by the independent Spring Boot applications. The ticket service owns workflow orchestration; each provider owns its data and exposes real REST APIs. Browser calls use the gateway. The gateway checks JWT signatures and expiry, then replaces client-supplied identity headers with account and role claims. Provider services accept gateway traffic only with the shared gateway key; internal provider APIs also require the internal service key.

## Service ownership

| Module | Owns | Local store | Main responsibilities |
| --- | --- | --- | --- |
| `service-customer` | account, address, appliance, authorization ledger | H2 memory | registration/login, profile, appliance list, simulated payment holds/capture/credit |
| `service-technician` | technician, dispatch slots | H2 file shared by local instances | skill/zone matching, six windows per day, slot lock/confirm/release |
| `service-parts` | inventory, reservation, markup | H2 memory | quote, atomic stock reservation, release/consume, short quote cache |
| `service-ticket` | ticket, timeline event, invoice | H2 memory | booking saga, status machine, authorization checks, SLA handling, aggregation |
| `service-gateway` | none | none | routes, JWT validation, role identity headers, CORS |
| `service-common` | none | none | API envelopes, error type, JWT utility, internal-key policy, contracts |

## Booking saga

The service boundary spans four independent H2 databases, so a single SQL transaction cannot cover a booking. The ticket orchestrator persists an idempotent ticket record and then executes reserve/confirm operations. On failure it calls compensations for the slot, part, and payment authorization already acquired. Provider operations use ticket/reservation identifiers so retries and duplicate client requests do not create duplicate bookings.

1. Validate role, appliance ownership, category, service date, part category, and idempotency key.
2. Create the request record and reject an already-open ticket for the appliance.
3. If the selected part is out of stock, keep an `AWAITING_PARTS` exception with no slot or payment authorization.
4. Select a certified technician and open time window; lock the unique technician/date/window slot.
5. Reserve stock and place a simulated customer hold for the diagnostic fee plus estimated labour/part amount.
6. Confirm all three reservations, then transition to `SCHEDULED`.
7. If an operation fails, release every earlier hold. A failed cleanup leaves DRAFT / COMPENSATION_PENDING. The five-second recovery scanner retries cleanup by ticket identity, including resources whose response was lost, then cancels the cleaned draft.

An in-process synchronized booking entry point prevents concurrent duplicate processing in one ticket instance; the database unique active-appliance index and idempotency key protect persisted records. Across multiple ticket replicas, a distributed idempotency lock is not implemented; run one ticket instance for this local demonstration.

## Workflow and policy

Normal states are `DRAFT → SCHEDULED → DISPATCHED → ON_SITE → DIAGNOSED → APPROVED` or `APPROVAL_PENDING → REPAIRING → COMPLETED → INVOICED → CLOSED`. Rejected, cancelled, and awaiting-parts paths are terminal or parked exceptions. The ticket service checks allowed prior states before each mutation.

- Diagnostic fee: CNY 60; it is credited on the generated invoice.
- Quote at or below CNY 3,000 and the customer cap auto-approves; other quotes require consent.
- SLA targets: emergency 4 hours, standard 24 hours, scheduled 48 hours.
- Labour and parts have a 90-day simulated warranty; rework links to the original ticket and has no labour or parts charge.
- Cancellation before dispatch is free; after dispatch the callout fee is 50% of the diagnostic fee.
- One active ticket per appliance; one technician can hold a given date/window once.
- Reservation expiry and stale authorization cleanup run every minute.
- SLA delay beyond two hours issues a one-time simulated callout credit.

## Local-only tradeoffs

The requested Java 21 baseline was reconciled with the official Spring Cloud Alibaba compatibility matrix by selecting Spring Boot 3.5.0, Spring Cloud 2025.0.0, and Spring Cloud Alibaba 2025.0.0.0. The supplied brief uses an older JDK 17 / Boot 3.0.2 generation. A local H2 file is used only for technician slots because two local technician processes must share uniqueness and locking; other service databases remain in-memory H2. Nacos is the only local infrastructure service required. MySQL and Redis are not required.

The local launcher uses demo-only signing and internal keys. Do not expose these values outside localhost. The application simulates payment authorization and invoicing; it does not connect to a payment processor or send invoices externally.

## Statements and maintenance

StatementController consolidates invoices by completion month and account ownership. Technician views filter by assignment. Admin settlement acknowledgement records gross invoice labour once per ticket; no commission rate or bank transfer is invented. The scope provides no contractual payout percentage.

Catalog price changes clear pricing cache. Diagnosis keeps the reserved unit price. Removing technician coverage is blocked while future assignments exist. Fixed capacity and SLA tiers preserve the business rules.

Only one ticket instance is supported. Booking lost-response and temporary cleanup outage recovery was verified. Every interruption during diagnosis, rescheduling and invoicing was not fault-injected. In-memory stores do not provide recovery across an entire machine crash.
