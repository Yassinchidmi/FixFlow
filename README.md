# FixFlow Appliance Repair Dispatch Platform

FixFlow is a local, multi-service repair booking and dispatch demonstration. It includes a Vue 3 console and independently runnable Spring Boot services for customer accounts, technician capacity, parts, tickets, and the API gateway.

The console now includes an English / 中文 selector and a floating customer AI assistant. AI guidance uses an optional server-side Gemini key; booking and ticket lookup work without one. See [setup, demonstration, scope and verification](docs/ai-assistant-i18n.md).

## Stack and version decisions

- Java 21, Maven, Spring Boot 3.5.0, Spring Cloud 2025.0.0, Spring Cloud Alibaba 2025.0.0.0
- Nacos 3.0.3 for local service discovery and configuration; OpenFeign and Spring Cloud LoadBalancer for service calls
- Sentinel protection around ticket booking; MyBatis-Plus and H2 in every data-owning service; JWT for login
- Vue 3, Vite 5, Vue Router, Pinia, Axios, and Element Plus

The supplied course baseline uses JDK 17 and Spring Boot 3.0.2 / Spring Cloud 2022.0.0 / Spring Cloud Alibaba 2022.0.0.0. This project uses Java 21 as requested and the matched 3.5 / 2025.0 / 2025.0.0.0 generation. The official Spring Cloud Alibaba matrix lists this pairing; Spring Boot 3.5 supports Java 21. See the [SCA version matrix](https://sca.aliyun.com/en/docs/2025.x/overview/version-explain/) and [Boot 3.5 requirements](https://docs.spring.io/spring-boot/3.5/system-requirements.html).

## Run on Windows

Required: JDK 21, Maven 3.9 or later, Node.js 20 or later, and PowerShell 5.1 or later. The first install needs internet access to retrieve Maven/npm dependencies and the local Nacos archive. No MySQL or Redis server is required.

From PowerShell in this folder:

```powershell
Set-ExecutionPolicy -ExecutionPolicy Bypass -Scope Process
.\scripts\build.ps1
.\scripts\install-nacos.ps1
.\scripts\run-demo.ps1
```

Nacos 3.0.3 is about 196 MB. If the automatic download is slow, use the [official Nacos 3.0.3 ZIP](https://github.com/alibaba/nacos/releases/download/3.0.3/nacos-server-3.0.3.zip). Save it as `tools\nacos-server-3.0.3.full.zip`; this preserves any partial `tools\nacos-server-3.0.3.zip`. Then rerun `.\scripts\install-nacos.ps1`. The installer checks the completed file size against the official GitHub release and uses it for extraction. The automatic path can resume the partial `.zip` with `curl.exe`.

Allow up to a few minutes for the first start while Nacos and the Spring services initialize. The scripts start processes in hidden windows and write logs to `logs\`. Stop them with `.\scripts\stop-all.ps1`.

| Component | Port | Local address |
| --- | ---: | --- |
| Nacos API / console | 8848 / 8080 | http://localhost:8080 |
| API Gateway | 7000 | http://localhost:7000 |
| Customer | 8071 | Internal service |
| Technician instances | 8072, 8073 | Internal service, shared local slot store |
| Parts | 8074 | Internal service |
| Ticket orchestrator | 8091 | Internal service |
| Vue console | 5173 | http://localhost:5173 |

All browser API requests go through the gateway at port 7000. The service ports are exposed for local development and health checks; the gateway is the intended browser entry point.

## Demonstration accounts

All seeded accounts use password `FixFlow!23`.

| Role | Phone | Use |
| --- | --- | --- |
| Customer | `13900000001` | Standard booking and ticket lifecycle |
| Customer | `13900000003` | Low-balance authorization failure demonstration |
| Property manager | `13900000004` | Multi-unit booking role |
| Dispatcher | `13800000001` | Dispatch board, queue, ticket assignment |
| Technician | `13700000001` | Check-in, diagnosis, repair and completion |
| Administrator | `13800000002` | Operations and part-markup governance |

Seed records are created by each owning service on startup. Customer, parts, and ticket data use in-memory H2 and reset with those service processes. Technician slots use a local H2 file shared by ports 8072 and 8073 so a slot cannot be locked independently by each replica. See [database and seed data](docs/data-and-seed.md).

## Project map

- `service-common`: shared response, JWT, security, and Feign DTO contracts
- `service-customer`: login/registration, appliances, addresses, account authorization ledger
- `service-technician`: certified technician profiles, slot search and atomic holds
- `service-parts`: stock, quotes, reservations, cache, and Nacos-backed markup
- `service-ticket`: booking saga, ticket lifecycle, invoices, warranty, exceptions, and governance probes
- `service-gateway`: JWT validation, role claims, CORS, and gateway routes
- `front-end`: responsive Vue console with sign-in, booking, dispatch, ticket detail, and exception queue
- `scripts`: Windows build/start/stop and local Nacos installation

Read the [architecture](docs/architecture.md), [API guide](docs/api.md), [testing guide](docs/testing.md), and [demo scenario](docs/demo-scenario.md) before presenting.

## Local security note

The Windows scripts set fixed development-only JWT and internal-service keys so the demo starts with no manual configuration. They are not production credentials. Change them before exposing any service outside localhost. For manual startup, set the same `FIXFLOW_JWT_SECRET`, `FIXFLOW_GATEWAY_KEY`, and `FIXFLOW_INTERNAL_KEY` in every service and the gateway process.

## Current verification and workspace tools

Integrated verification on 3 December 2026 passed: 8 JUnit tests, 36 API acceptance checks, 9 browser workflows at six viewport sizes, administration UI checks, and a live lost-response recovery test. See `docs/verification-report.md` for evidence and limits.

Restart fresh demonstration data with `.\scripts\run-demo.ps1 -Restart`. Add `-Rebuild` to compile and test first. The build script runs Maven tests and the frontend production build. A full start creates a fresh shared technician directory; previous directories remain intact.

Profile menu → **Statements & administration** shows monthly invoices. Technicians see only their jobs. Administrators can acknowledge simulated gross-labour settlement and maintain catalog prices, certifications and zones. Held parts retain their agreed prices. SLA tiers remain fixed at 4 / 24 / 48 hours.

Nacos console: `http://localhost:8080`. On this laptop its local admin was initialized as `nacos` / `FixFlowNacos!23`. A fresh Nacos installation asks you to initialize a password; choose and save your own. This console account is separate from application accounts.
