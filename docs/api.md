# API guide

The Vue application uses `http://localhost:7000` (the Vite development proxy also targets port 7000). Successful responses use `{ "code": 0, "message": "Success", "data": ... }`. Errors use the same envelope and an HTTP error status where appropriate. Requests that require login send `Authorization: Bearer <JWT>`; the gateway supplies `X-Account-Id` and `X-Role` from the verified claims.

## Authentication and customer data

| Method | Gateway path | Access |
| --- | --- | --- |
| `POST` | `/service-customer/auth/login` | Public; phone and password |
| `POST` | `/service-customer/auth/register` | Public; creates a customer and first address |
| `GET` | `/service-customer/customer/{id}` | Own account, dispatcher, or admin |
| `GET` | `/service-customer/customer/{id}/addresses` | Own account, dispatcher, or admin |
| `GET` | `/service-customer/customer/{id}/appliances` | Own account, dispatcher, or admin |
| `POST` | `/service-customer/customer/{id}/appliances` | Account owner |

## Technician availability

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/service-tech/tech` | List technician profiles |
| `GET` | `/service-tech/tech/{id}` | Read a profile |
| `GET` | `/service-tech/tech/candidates?zoneCode=Zone%20A&category=REFRIGERATION&date=YYYY-MM-DD` | Certified candidates and open windows |
| `GET` | `/service-tech/tech/slots/{date}` | Dispatcher slot board |
| `GET` | `/service-tech/tech/lb/port` | Instance identity used by the load-balancer probe |

Slot lock, confirm, and release routes under `/service-tech/tech/slots/*` are service-internal and require `X-Internal-Key`.

## Parts

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/service-parts/parts/quote/{code}` | Current quote and available stock |
| `GET` | `/service-parts/parts/stock/{code}` | Warehouse count |
| `GET` | `/service-parts/parts/cache/probe/{code}` | Cache behavior probe |
| `PUT` | `/service-parts/admin/markup` | Admin-only Nacos markup update; JSON `{ "markupPercent": 18 }` |

Reservation, confirmation, release, and consume endpoints under `/service-parts/parts/*` are internal and require `X-Internal-Key`.

## Tickets

| Method | Path | Purpose / expected role |
| --- | --- | --- |
| `GET` | `/service-ticket/tickets/preview?applianceId=1&date=YYYY-MM-DD&priority=STANDARD` | Customer booking estimate and available candidates |
| `POST` | `/service-ticket/tickets` | Customer/property manager booking; accepts `idempotencyKey` in JSON; duplicates return the original ticket |
| `GET` | `/service-ticket/tickets?state=SCHEDULED&search=FF-` | Customer's own, assigned tech's, or operations list |
| `GET` | `/service-ticket/tickets/exceptions` | Dispatcher/admin exception queue |
| `GET` | `/service-ticket/tickets/{id}` | Owner, assigned technician, dispatcher, or admin detail |
| `POST` | `/service-ticket/tickets/{id}/dispatch` | Dispatcher/admin |
| `POST` | `/service-ticket/tickets/{id}/check-in` | Assigned technician or operations |
| `POST` | `/service-ticket/tickets/{id}/quote` | Diagnosis and quote, assigned technician or operations |
| `POST` | `/service-ticket/tickets/{id}/approve` | Customer or operations; body `{ "approved": true, "reason": "..." }` |
| `POST` | `/service-ticket/tickets/{id}/start` | Assigned technician or operations |
| `POST` | `/service-ticket/tickets/{id}/complete` | Repair completion and invoice |
| `POST` | `/service-ticket/tickets/{id}/close` | Customer or operations |
| `POST` | `/service-ticket/tickets/{id}/cancel` | Owner or operations; optional `{ "reason": "..." }` |
| `POST` | `/service-ticket/tickets/{id}/retry-booking` | Operations retry for an unscheduled draft/exception |
| `POST` | `/service-ticket/tickets/{id}/rework` | Owner or operations; creates linked warranty work |
| `GET` | `/service-ticket/tickets/governance/lb/{count}` | Load-balancer probe |
| `GET` | `/service-ticket/tickets/degrade/{fail}` | Sentinel fallback demonstration |

Ticket mutations enforce roles and allowed prior states in the ticket service. A UI route guard is not treated as authorization. For the request records and exact fields, see `service-common/src/main/java/com/fixflow/common/dto/Contracts.java`.

## Health and local service addresses

Each Spring service exposes `/actuator/health` on its service port. Browser API calls should use the gateway rather than calling a provider directly. Internal Feign calls carry the shared service key; the gateway strips untrusted identity/internal-key headers from browser requests and rebuilds identity from the JWT.

## Additional operations

| Method | Path | Body / role |
| --- | --- | --- |
| GET | /service-customer/customer | Operations customer directory |
| POST | /service-customer/customer/{id}/addresses | {line, zoneCode, postcode}; owner/operations |
| POST | /service-customer/customer/{id}/demo-balance | {amount}; simulated credit |
| GET | /service-customer/auth/ledger/{id} | Authorized payment activity |
| GET | /service-parts/parts | Live catalog |
| POST | /service-parts/admin/stock/{code} | {quantity}; dispatcher/admin |
| PUT | /service-parts/admin/catalog/{code} | {basePrice}; admin |
| PUT | /service-tech/tech/{id}/skills | {zones, certifications}; admin |
| POST | /service-ticket/tickets/{id}/reschedule | {serviceDate, technicianId, timeWindow}; owner/ops |
| GET | /service-ticket/reports/monthly?month=YYYY-MM | Own or assigned invoices; operations sees all |
| POST | /service-ticket/reports/settle/{ticketId} | Admin simulated gross-labour acknowledgement |

Operations can pass customerId in preview/booking to act for a customer. Other roles cannot impersonate accounts. All dates use ISO YYYY-MM-DD regardless of browser locale.

Cleanup-by-ticket endpoints under /service-parts/parts/release-ticket/{id} and /service-tech/tech/slots/release-ticket/{id} are internal only. They cover lost responses before the orchestrator learns resource IDs.
