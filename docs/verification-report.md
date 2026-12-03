# FixFlow verification report

Date: 3 December 2026 (Asia/Shanghai)  
Project: `C:\Users\yassi\Downloads\FixFlow`  
Application: http://localhost:5173  
Nacos console: http://localhost:8080

The local academic application is running and its principal workflows pass the executed checks. This report does not claim perfect software or exhaustive testing.

## 1. Completed and verified

| Area | Result / evidence |
| --- | --- |
| Backend | Maven verify: all modules build; 8 JUnit tests, zero failures/errors/skips (4 parts, 4 ticket recovery) |
| Frontend | Production build succeeds; Vite reports a non-fatal large-chunk advisory |
| Runtime | Nacos, customer, parts, ticket, gateway and two technician instances run; all six backend health endpoints report UP |
| API acceptance | 36 passing checks through the gateway, including authentication, roles, ownership, booking, conflicts, money, stock, cancellation, diagnosis, approval, invoice, warranty, rescheduling and governance |
| Browser workflows | 9 passing end-to-end workflows in installed Chrome, including registration and complete customer/dispatcher/technician lifecycle; no uncaught browser errors |
| Responsive UI | All five required views checked at 1440, 1024, 768, 390, 320 and 844x390 landscape; page overflow checks pass |
| Administration | Browser checks pass for monthly statement, simulated settlement, catalog price and certification forms; additional dialog widths 1440/768/390/320 |
| Failure recovery | Real HTTP fault proxy commits a parts hold then drops its response; initial cleanup returns 503; scheduler restores stock, slot and balance and cancels the pending draft |
| Governance | Nacos registration; technician ports 8072/8073; invalid/expired JWT rejection; Sentinel fallback and open circuit; cache hit; hot markup change and restore |
| Performance sample | 20 concurrent warmed ticket-list requests: P95 68 ms; warmed aggregate detail 39 ms; open-circuit fallback 7 ms |
| Windows scripts | Fresh startup exercised successfully; frontend restart with quoted path tested; PowerShell scripts parse successfully |
| Deliverables | Updated source/docs, source ZIP, validated 11-slide PPTX, and real captioned system recording |

The API suite tests concurrent duplicate cancellation/completion, payment hold/release, reservation/release, and independent stock oversell. It also tests the browser-locale date regression and preservation of an existing part reservation's price after catalog edits.

### Significant fixes

- Cancelled or invoiced tickets no longer block legitimate rebooking/warranty work through a stale appliance uniqueness key.
- Ownership is checked before idempotency lookups; forged warranty parents are rejected.
- Account, stock and ticket mutations serialize concurrent updates and make duplicate operations safe.
- Lost provider responses are compensated by ticket identity; failed cleanup remains retryable.
- Technician login no longer loops; completion uses approved labour rather than total quote.
- Feign date paths use ISO dates even with an en-GB browser locale.
- UI adds registration, addresses, demo credit, appliance creation, real catalog data, rescheduling, stock receipt, statements and admin controls.

## 2. Implemented but not fully verified

- SLA and expiration scanners have targeted unit coverage; no actual 24-hour or 90-day live soak was performed.
- Recovery was fault-injected during booking. Every network/crash timing during diagnosis, rescheduling and invoicing has not been tested.
- Responsive Chrome viewport tests are not certification on physical phones, Safari, Firefox or accessibility assistive technologies.
- Performance values are one local sample, not P95 measurements for every endpoint or a production load guarantee.
- PPTX package, layout, notes and import checks pass and all slides were rendered/reviewed. Native PowerPoint slideshow execution was not independently verified.
- Windows launchers ran on this laptop; a clean second-machine install was not tested.

## 3. Not completed, with reasons

- Annual-service-plan subscription sales: described as a revenue concept, but subscription prices, renewals and entitlements are unspecified in the phase-one workflows.
- Contractual commission calculation and real technician payout: no payout rate is supplied, and live payment rails are outside phase one. Delivered settlement is explicitly simulated gross labour per completed job with admin acknowledgement.
- Arbitrary SLA-tier editing, creation of new appliance categories/warehouses and technician login provisioning: the demo retains the mandated SLA rules and seeded operating catalog. Existing prices, certifications and zones are editable.
- Production durable storage, multi-ticket-instance coordination, real card/wallet processing, external notifications and native apps: outside the defined single-machine demonstration boundary.

## Run and present

From PowerShell in the project folder:

```powershell
.\scripts\run-demo.ps1 -Restart
```

Add `-Rebuild` to run builds and tests first. A complete restart resets customer/parts/ticket memory data and creates a fresh shared technician directory. Previous technician directories and the original database remain intact.

All application demo passwords: `FixFlow!23`.

| Role | Login |
| --- | --- |
| Customer Mia | 13900000001 |
| Dispatcher | 13800000001 |
| Technician Alex | 13700000001 |
| Administrator | 13800000002 |
| Property manager | 13900000004 |
| Low-balance customer | 13900000003 |

Nacos has a separate local account on this laptop: `nacos` / `FixFlowNacos!23`.

Open the profile menu for **Statements & administration**. Open **Governance lab** from the dispatch board. Use `docs/testing.md` to repeat checks against fresh data.

## Evidence files

`FixFlow_Verification_Evidence.zip` contains API, browser, administration and fault-test JSON, screenshots, build/test logs and slide validation. `FixFlow_Source.zip` contains the source and both supplied DOCX requirements; generated dependencies, runtime databases and secrets/session tokens are excluded. The recording contains real browser interactions and explanatory captions; it has no spoken narration.
