# Build, testing, and verification guide

## Reproducible builds

From the project root:

    .\scripts\build.ps1
    Set-Location .\front-end
    npm.cmd install
    npm.cmd run build

The backend reactor contains the shared module and five runnable Spring Boot applications. The frontend build emits the production bundle into front-end\dist.

## Current technician verification record

| Check | Result | Evidence |
| --- | --- | --- |
| Technician Maven package | PASS | mvn -pl service-technician -am -DskipTests package completed with BUILD SUCCESS; root, service-common, and service-technician succeeded. Tests were skipped by the requested flag. |
| Spring Boot JAR manifest | PASS | Main-Class is org.springframework.boot.loader.launch.JarLauncher; Start-Class is com.fixflow.tech.TechnicianApplication; Spring Boot version is 3.5.0. |
| Technician startup and H2 connection | PASS with isolated temporary data | Service started on port 8072, Actuator returned UP, and Hikari opened a file-backed H2 connection under the current process temporary directory. |
| Seeded technician API data | PASS after polling | Authenticated GET /service-tech/tech returned HTTP 200, code 0, and Alex Rivera, Jordan Wu, and Sam Patel. |
| API gateway-key guard | PASS | The same GET without X-Gateway-Key returned HTTP 401; with the configured X-Gateway-Key it returned HTTP 200. This was a direct technician-service check, not a JWT-through-gateway test. |
| Nacos readiness and registration | PASS | Nacos 3.0.3 readiness succeeded; technician startup log reported registration finished. |
| Nacos service discovery | PASS | Nacos v1 instance-list API returned one healthy service-technician instance in DEFAULT_GROUP on port 8072. |
| Existing project-local H2 file | NOT VERIFIED | The service JVM reported the project data folder as not writable in this sandbox, and H2 reported the existing database/lock as in use. The files were left untouched; verification used a separate temporary H2 file. |
| Current backend test phase | NOT RUN | The requested Maven command included -DskipTests. The historical full test and parts unit-test results below predate this verification. |
| Backend API integration tests | NOT PRESENT | No backend API integration-test classes are currently defined. |
| Frontend production build | PASS historically | npm.cmd run build passed with Vite 5.4.21 and 1,677 transformed modules. |
| Nacos archive integrity | PASS historically | 195,994,435-byte Nacos 3.0.3 ZIP passed CRC validation; SHA-256 801b694fed684daef926915a1632b7df056debbf48449a3ce140a3f4243d4978. |
| Full booking/cancellation/compensation workflows | NOT VERIFIED | No customer, parts, ticket, or gateway services were started in this technician-priority check. |
| Responsive browser inspection | NOT VERIFIED | Implemented layouts still need live inspection at 1440px, 1024px, 768px, 390px, and 320px widths. |

The verified runtime process used FIXFLOW_DATA_DIR under the temporary directory because the Codex sandboxed Java process could not write to the project-local data folder. The pre-existing data/fixflow_technician.mv.db and data/fixflow_technician.lock.db were not deleted, reset, or overwritten. The lock file records a server endpoint of 10.128.251.112:10215, which was not reachable from this environment; its ownership remains unresolved. Do not manually remove the lock or database files.

The JAR built in this verification is 50,319,758 bytes and has SHA-256 61181E9FAD24B84705ED3E81CC2A62655DDEAA75E67D3B7B87D39A86CCA0C7. The runtime API check verified only the technician service gateway-key guard. It did not verify user JWT authentication, role authorization, gateway routing, or the full platform workflow.

Historical tests: a prior full Maven test phase passed before the H2 URL correction. Three PartsServiceTest unit cases passed for duplicate reservation, out-of-stock rejection, and idempotent release. Those results do not cover API integration, authentication, booking saga compensation, multi-instance locking, or browser responsiveness.
## Local API smoke tests

Start Nacos, all backend services, and the frontend as shown in the root README. These examples use PowerShell and the local gateway:

```powershell
$login = Invoke-RestMethod http://localhost:7000/service-customer/auth/login -Method Post -ContentType 'application/json' -Body '{"phone":"13900000001","password":"FixFlow!23"}'
$token = $login.data.token
$headers = @{ Authorization = "Bearer $token" }
Invoke-RestMethod 'http://localhost:7000/service-ticket/tickets/preview?applianceId=1&priority=STANDARD' -Headers $headers
```

Run each workflow from the UI when possible so the validation and error states are checked with the API results.

## Acceptance cases

1. Sign in with the seeded customer; confirm an invalid password is rejected and no token is stored.
2. Try an operations-only exception endpoint with a customer token; confirm HTTP 403.
3. Preview then book an available refrigerator part; confirm the ticket is scheduled and has technician, slot, part reservation, and payment hold in the aggregate.
4. Repeat the same booking request/idempotency key; confirm it returns the existing ticket without decrementing stock twice.
5. Select `FRIDGE_CONTROL` (zero stock); confirm `AWAITING_PARTS` and no reserved slot/payment hold. Use retry after stock is replenished.
6. Sign in as `13900000003`; confirm the CNY 120 balance cannot authorize a normal compressor visit and the slot/part holds are released.
7. Dispatch and cancel a separate ticket; confirm the post-dispatch cancellation fee is CNY 30 and resources are released.
8. Dispatch, check in, diagnose, auto-approve a quote below CNY 3,000, start repair, and complete; confirm an invoice, CNY 60 diagnostic credit, and 90-day warranty.
9. Submit a quote above CNY 3,000; confirm customer approval is required.
10. Open the same date's slot board through technician replicas; confirm a held/booked slot is unavailable on both ports.
11. Use the admin governance controls to inspect the two technician instance ports, Sentinel fallback, cached part quote, and Nacos markup refresh.
12. Inspect all five views at 1440px, 1024px, 768px, 390px, and 320px widths; check that menus, forms, dialogs, cards, tables, and long labels remain usable without page-level horizontal scrolling.

## Troubleshooting

- `mvn` cannot resolve dependencies: check internet access and rerun `.\scripts\build.ps1`.
- Nacos does not start: confirm Java 17 or later is on `PATH`; inspect `tools\nacos-server-3.0.3\logs` and port 8848.
- A service is unhealthy: inspect its matching `logs\<service>-<port>-error.log` and `.log` files.
- Port already in use: stop the previous FixFlow process with `.\scripts\stop-all.ps1`, or identify the other program before freeing the port.
- Frontend requests fail: confirm the gateway is healthy on port 7000 and `front-end\vite.config.js` proxies `/api` to it.
- Duplicate/used technician windows: slot records are shared and persistent in local H2. Stop services before clearing the generated technician database files as described in `data-and-seed.md`.

## Customer service verification record (2026-12-02)

| Check | Result | Evidence |
| --- | --- | --- |
| Customer Maven package | PASS | mvn -pl service-customer -am -DskipTests package completed with BUILD SUCCESS after repository write access was granted; Maven cache contents were preserved. Tests were skipped by the requested flag. |
| Spring Boot JAR manifest | PASS | Main-Class is org.springframework.boot.loader.launch.JarLauncher; Start-Class is com.fixflow.customer.CustomerApplication. |
| Nacos readiness | PASS | Nacos 3.0.3 became ready using a temporary isolated home and local-only auth values. The existing installed Nacos Derby data directory was not used. |
| Startup and database connectivity | PASS | Customer service started on port 8071; /actuator/health and components.db reported UP. Hikari logged a connection to jdbc:h2:mem:fixflow_customer. |
| Seed login and JWT issuance | PASS | POST /service-customer/auth/login accepted the seeded customer account (id 4, role CUSTOMER) and returned a JWT. Decoded claims were sub=4, role=CUSTOMER. The seed source maps the account to Mia Chen. |
| Invalid credentials | PASS | Wrong password returned HTTP 401 with code 40101. |
| Protected customer APIs | PASS | Without the gateway key, profile returned HTTP 401. With gateway key and account headers, profile returned HTTP 200 and the appliances endpoint returned the seeded Samsung and LG appliances. |
| Account ownership | PASS | Requesting another account's profile returned HTTP 403 with code 40301. This verified the explicit ApiExceptionHandler import added to CustomerApplication after the first runtime attempt exposed HTTP 500 for this business error. |
| Nacos discovery | PASS | Nacos instance-list API returned one healthy service-customer instance at port 8071 in DEFAULT_GROUP. |
| Existing database preservation | PASS | Customer H2 is in-memory. Nacos used a temporary home; existing project H2 and Nacos Derby files were not reset or overwritten. |
| Customer automated tests | NOT RUN | The successful package command used -DskipTests; no claim is made that customer automated tests ran. |
| Gateway JWT validation / cross-service integration | NOT VERIFIED | The service issued a JWT and its direct protected APIs were checked with the gateway key and ownership headers. JWT validation through the API Gateway and Feign calls remain for the integrated phase. |

The ownership-error handler correction was rebuilt with Maven before the passing runtime checks. The initial isolated Nacos attempts failed because its auth identity settings were empty; the final passing check supplied temporary runtime-only values and did not change the installed Nacos config or data.

## Parts service verification record (2026-12-02)

| Check | Result | Evidence |
| --- | --- | --- |
| Maven package and unit tests | PASS | mvn -pl service-parts -am package completed with BUILD SUCCESS. Four PartsServiceTest tests passed; no Maven cache was deleted. |
| Spring Boot JAR manifest | PASS | Main-Class org.springframework.boot.loader.launch.JarLauncher; Start-Class com.fixflow.parts.PartsApplication. |
| Nacos readiness and registration | PASS | Isolated Nacos 3.0.3 reported ready; Nacos instance-list returned one healthy service-parts endpoint on port 8074 in DEFAULT_GROUP. |
| Startup and database | PASS | Actuator returned UP; Hikari logged a connection to jdbc:h2:mem:fixflow_parts. |
| Quote and pricing cache | PASS after fix | FRIDGE_COMPRESSOR quote returned base CNY 420.00, 18% markup, unit CNY 495.60, stock 2. A subsequent cache probe reported a hit. |
| API key guards | PASS | Quote without X-Gateway-Key returned HTTP 401. Reservation without X-Internal-Key returned HTTP 401. |
| Reservation stock protection | PASS | Internal reserve for ticket 930001 reduced available stock 2 to 1 and raised reserved stock to 1. Duplicate request returned reservation id 1 without further stock change. |
| Release compensation | PASS | Releasing reservation 1 twice restored stock to available 2 / reserved 0 without a second stock adjustment. |
| Out-of-stock behavior | PASS | Attempting FRIDGE_CONTROL reservation returned business code 40902; available and reserved stock both remained 0. |
| Markup role and refresh | PASS | CUSTOMER role was denied with HTTP 403/code 40301. ADMIN role published 20% to Nacos; the quote refreshed to CNY 504.00 without restarting the service. |
| Existing database preservation | PASS | Parts used in-memory H2. Nacos used a temporary home; project database files were not reset or overwritten. |

The live checks found and fixed two implementation defects before passing: PartsApplication did not import the shared ApiExceptionHandler, and PartsService called its own cacheable method directly, bypassing Spring's cache proxy. Error mapping is now imported explicitly and pricing is implemented by the separate PartPricingService bean.

## Ticket service standalone verification record (2026-12-02)

| Check | Result | Evidence |
| --- | --- | --- |
| Maven package | PASS | mvn -pl service-ticket -am package completed with BUILD SUCCESS. The module contains no test sources; Maven reported no tests to run. |
| Spring Boot manifest | PASS | Main-Class org.springframework.boot.loader.launch.JarLauncher; Start-Class com.fixflow.ticket.TicketApplication. |
| Nacos Config startup | PASS | Added optional fixflow-ticket.properties import and config client settings after the first launch failed the Nacos import check. The rebuilt app started and subscribed to the config id. |
| Health and database | PASS | Actuator reported UP and Hikari connected to jdbc:h2:mem:fixflow_ticket. |
| Ticket list API | PASS | No gateway key returned HTTP 401. With the gateway key and customer account/role headers, GET /service-ticket/tickets returned code 0 and an empty list from the new in-memory database. |
| Role authorization | PASS | CUSTOMER access to GET /service-ticket/tickets/exceptions returned HTTP 403/code 40301. |
| Sentinel fallback | PASS | The normal probe returned capability Sentinel / observation normal. The intentional failure returned Sentinel fallback / observation fallback. |
| Nacos registration | PASS | Nacos instance-list returned one healthy service-ticket instance on port 8091 in DEFAULT_GROUP. |
| Feign booking chain | NOT VERIFIED | Customer, technician, and parts downstream calls were not part of this standalone run; they will be exercised in the integrated run. |
| Existing database preservation | PASS | Ticket uses in-memory H2. Nacos used an isolated temporary home; existing project database files were not touched. |
