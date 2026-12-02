# FixFlow project status

**Updated:** 2026-12-02  
**Status:** Technician and customer services have been separately rebuilt and runtime-verified. Technician runtime used isolated H2 because the existing file database lock is unresolved; customer used in-memory H2. Existing project database files remain untouched. Parts, ticket, gateway, full workflow, and live frontend checks are still pending.

## Completed and verified

- Read both supplied project documents and mapped their requirements in docs/requirements-traceability.md.
- Selected and documented Java 21 with Spring Boot 3.5.0, Spring Cloud 2025.0.0, and Spring Cloud Alibaba 2025.0.0.0.
- Implemented the Maven reactor, shared module, customer, technician, parts, ticket, and gateway services.
- Implemented the five required Vue views: sign-in, customer booking, dispatcher board, ticket detail, and exception queue.
- Added responsive layouts for desktop, tablet, and phone. Ticket and exception tables switch to card layouts on smaller screens. Frontend production build passed; visual browser inspection remains pending.
- Added Windows build, startup, Nacos install, technician replica, frontend, and stop scripts.
- Added architecture, API, database/seed, testing, demo scenario, and requirements traceability documentation.
- The requested command, mvn -pl service-technician -am -DskipTests package, completed with BUILD SUCCESS on 2026-12-02. The reactor root, service-common, and service-technician all succeeded. Missing dependencies were downloaded online; no Maven cache files were deleted. This command skipped tests.
- Read-only inspection of service-technician/target/service-technician-1.0.0.jar confirmed a Spring Boot executable archive: Main-Class org.springframework.boot.loader.launch.JarLauncher, Start-Class com.fixflow.tech.TechnicianApplication, Spring-Boot-Version 3.5.0, and BOOT-INF/classes plus BOOT-INF/lib. JAR size: 50,319,758 bytes. SHA-256: 61181E9FAD24B84705ED3E81CC2A62655DDEAA75E67D3B7B87D39A86CCA0C7.
- Started the technician service on port 8072 with an isolated H2 file under the current process's temporary directory. Actuator health returned UP, and Hikari logged a successful connection to that H2 file.
- Waited for technician seed records, then verified GET /service-tech/tech. Without X-Gateway-Key it returned HTTP 401. With the configured gateway key it returned HTTP 200, code 0, and the three seeded technicians: Alex Rivera, Jordan Wu, and Sam Patel.
- Started Nacos 3.0.3. Its v3 readiness endpoint reported ready. The technician log reported registration complete, and the Nacos v1 instance-list API returned one healthy service-technician instance on port 8072 in DEFAULT_GROUP.
- Verified the Nacos 3.0.3 ZIP previously: 195,994,435 bytes, CRC validation passed, SHA-256 801b694fed684daef926915a1632b7df056debbf48449a3ce140a3f4243d4978.
- A prior frontend install completed with 83 packages, and npm.cmd run build passed with Vite 5.4.21 and 1,677 transformed modules.
- A prior full Maven test phase passed historically before the current H2 correction. The existing parts service has three unit tests; no backend API integration-test classes are present.
- Created and visually inspected an 11-slide academic review deck, and created a source-only project ZIP with integrity checks. These outputs predate this technician rebuild.
- No Git repository was present in the project directory, so milestone commits could not be made.

- The requested command, mvn -pl service-customer -am -DskipTests package, completed with BUILD SUCCESS after the local Maven repository ACL allowed write access. The root, service-common, and service-customer modules succeeded; the command skipped tests, and no Maven cache entries were deleted.
- Read-only inspection of service-customer/target/service-customer-1.0.0.jar confirmed the Spring Boot JarLauncher Main-Class and com.fixflow.customer.CustomerApplication Start-Class.
- Started customer service on port 8071 with its configured in-memory H2 database. Actuator and the database health component both reported UP; Hikari logged a connection to jdbc:h2:mem:fixflow_customer.
- The seeded customer login returned HTTP 200 for account 4 with role CUSTOMER and a JWT. Decoded claims were sub=4, role=CUSTOMER. A bad password returned HTTP 401 / code 40101.
- Profile and appliance API checks passed with the gateway key and account headers; omitting the gateway key returned HTTP 401. The seeded account returned Samsung and LG appliances. A cross-account profile request returned HTTP 403 / code 40301.
- Fixed the customer service's shared ApiExceptionHandler component-scan gap by importing it in CustomerApplication; after rebuilding, ownership failures returned the intended 403 instead of HTTP 500.
- Nacos 3.0.3 became ready using a temporary isolated home and temporary local auth settings. Its instance-list API returned one healthy service-customer instance on port 8071 in DEFAULT_GROUP. The installed Nacos Derby directory was not used by this check.
- Built service-parts with mvn -pl service-parts -am package; BUILD SUCCESS and all four PartsServiceTest cases passed, including the added price calculation/rounding test.
- Verified the service-parts Spring Boot manifest (JarLauncher and PartsApplication), startup on port 8074, Actuator UP, and Hikari connection to jdbc:h2:mem:fixflow_parts.
- Verified quote output for FRIDGE_COMPRESSOR (base CNY 420.00, 18% markup, CNY 495.60), the pricing cache hit, protected reservation APIs, duplicate-request idempotency, release compensation, and out-of-stock code 40902 with no stock change.
- Fixed shared error-handler scanning in PartsApplication and corrected quote caching by moving cacheable pricing to PartPricingService. Live API checks returned HTTP 403/code 40301 for a non-admin markup request.
- Verified admin markup publication to Nacos and live refresh from 18% to 20% (unit price CNY 504.00), plus one healthy Nacos service-parts instance on port 8074.
- Built service-ticket with mvn -pl service-ticket -am package; BUILD SUCCESS. Ticket has no test source classes, so Maven reported no tests to run.
- Verified the Spring Boot JAR manifest, startup on port 8091, Actuator UP, and Hikari connection to jdbc:h2:mem:fixflow_ticket.
- Verified unauthenticated ticket list returned HTTP 401; customer list with the gateway key and account/role headers returned code 0. A CUSTOMER request to the operations exception queue returned HTTP 403/code 40301.
- Verified the Sentinel API normal response and its fallback response using the GovernanceProbe capability and observations fields.
- Verified one healthy service-ticket instance on port 8091 in Nacos DEFAULT_GROUP.
- Fixed TicketApplication to import ApiExceptionHandler and added an optional fixflow-ticket.properties Nacos Config import. The first launch exposed the missing import-check configuration; the rebuilt service started and subscribed successfully.
## Implemented but not fully verified

- Customer, parts, and ticket services are built and separately runtime-verified. The full Feign booking chain is pending; the gateway has not yet been verified.
- The direct technician API gateway-key check passed. JWT sign-in through the API Gateway, role permissions, cross-service Feign calls, booking, cancellation, compensation, and multi-instance slot locking were not tested in this verification.
- Responsive styles and all five frontend views are implemented, but live browser checks at desktop, tablet, and mobile sizes remain pending.
- No frontend runtime check or demo recording was performed.

## Current blocker and database preservation

- The source H2 correction remains in service-technician/src/main/resources/application.yml: AUTO_SERVER=TRUE is retained and DB_CLOSE_ON_EXIT=FALSE is absent.
- The existing project database is data/fixflow_technician.mv.db (20,480 bytes) and data/fixflow_technician.lock.db (151 bytes). Both were preserved; neither was deleted, reset, or overwritten during this verification.
- A Java filesystem check in this Codex execution environment reports the project folder and data folder as not writable to the service JVM, even though PowerShell reports the current Windows user has full control. Opening the existing database also failed with an H2 in-use/read-only error. Its lock record points to 10.128.251.112:10215; that endpoint was not reachable from this environment. I did not remove the lock or alter the database.
- Because of that sandbox restriction and unresolved lock ownership, successful runtime verification used a separate temporary H2 file. It verifies the built service and seed/API behavior, but it does not verify access to the existing project-local database.

## Important decisions and limitations

- The requested module and registry name is service-technician; the course API path uses service-tech.
- Booking is a reserve/confirm/release saga. AWAITING_PARTS remains a non-dispatchable exception without a slot or payment hold.
- Technician slot H2 uses a local file shared by the two technician processes so uniqueness can apply across replicas. Keep AUTO_SERVER=TRUE without DB_CLOSE_ON_EXIT=FALSE. Other services use in-memory H2. MySQL and Redis are not required.
- Payment authorization, capture, and invoices are simulated for demonstration.
- Local launcher keys are development-only and must not be exposed publicly.
- The review deck was finalized with a verified-copy fallback after Windows denied its atomic hard-link publication step.

## Next exact steps

1. Build and verify service-gateway, including JWT validation, routing, role filters, and Nacos discovery.
2. Run service-ticket integration through customer, technician, and parts Feign clients; verify booking compensation and lifecycle.
3. Run booking, payment/parts/technician reservation, cancellation, compensation, quote approval, invoice, warranty, and multi-instance slot-locking workflows.
4. Run the frontend against the gateway and inspect all five views at desktop, tablet, and mobile sizes.
5. Record the demo only after the end-to-end behavior is confirmed; refresh the source archive and documentation with final results.