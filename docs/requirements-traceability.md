# Requirements traceability - 3 December 2026

Requirements derive from both supplied DOCX documents and the master instruction. Read with `verification-report.md`. Verification means the executed checks, not proof of every failure timing.

| Scope | Implementation | Verification |
| --- | --- | --- |
| S-01 Accounts and authentication | Customer APIs, JWT gateway, address/appliance dialogs | Auth/ownership tests; browser registration |
| S-02 Skills and capacity | Certification/zone maintenance, six slots, shared H2 | Two-replica race; candidate selection; admin API/UI |
| S-03 Parts | Catalog, atomic inventory, reservation, receipt and price controls | Reserve/release/oversell concurrency; replenishment; cache |
| S-04 Orchestration | Feign saga, state machine, timeline, reschedule/retry | Booking to invoice; cancel/rework; locale; fault recovery |
| S-05 Payment and settlement | Balance hold/capture, invoice, statement, labour acknowledgement | Concurrent money tests; statement ownership; settlement |
| S-06 Governance | Nacos, Gateway, Feign, LoadBalancer, Sentinel, Spring Cache | Both ports; JWT failures; open circuit; cache; hot config |
| S-07 Console | Five Vue views with responsive layout | Nine browser workflows; six viewport sizes; visual review |
| S-08 Deliverables | Source, launchers, docs, tests, deck, recording | Build, startup and artifact checks |

## Business rules

| Rule | Implementation / evidence |
| --- | --- |
| BR-01 Unique technician window | SQL uniqueness and lock; cross-replica race |
| BR-02 Certification and zone match | Candidate filtering; validated admin changes |
| BR-03 No stock oversell | Conditional decrement and row lock; concurrency test |
| BR-04 Diagnostic 60 credited on invoice | Hold and invoice assertions |
| BR-05 Auto-approval up to 3,000 | Also respects customer cap; both branches tested |
| BR-06 SLA 4/24/48 hours | Tier deadline calculation; no long-duration live soak |
| BR-07 90-day free rework | Parent/owner/appliance validation; free child tested |
| BR-08 Free before dispatch / 30 after | Cancellation and duplicate-charge tests |
| BR-09 Six daily slots | Schedule generator and unique slot rows |
| BR-10 One open ticket per appliance | Unique active key; cancel/rebook and warranty tests |
| BR-11 Overdue by two hours credits 60 once | Recovery unit tests for idempotency/retry |
| BR-12 Central markup refresh | Nacos price 42.48 to 44.28, then config restored |

## Decisions and limitations

Java 21 supersedes Java 17 with the user's stated professor approval. Boot 3.5.0, Cloud 2025.0.0 and Alibaba 2025.0.0.0 are aligned. Technician replicas share local H2 to enforce one lock; other stores remain in memory. No MySQL or Redis is required.

Settlement records gross labour and an admin acknowledgement. The scope supplies no commission percentage, so no contractual payout formula was invented. Money movement is simulated.

Annual-service-plan sales are described as a revenue concept, but no subscription pricing, entitlement or renewal rules are supplied in phase-one workflows; subscription sales are not implemented. SLA tiers remain fixed to BR-06 instead of exposing arbitrary changes. Catalog maintenance edits seeded parts; new categories, warehouses and technician login provisioning are not implemented.

Performance sampling covers 20 concurrent ticket-list reads, one warmed aggregate and one open-circuit fallback. It does not establish P95 for every endpoint. Other browser engines, native devices and every network/crash permutation remain unverified.
