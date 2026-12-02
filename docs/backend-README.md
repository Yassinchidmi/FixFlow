# Backend services

## Build

Use JDK 21 and Maven 3.9+. From the project root run:

```powershell
.\scripts\build.ps1
```

The Maven reactor builds `service-common` first and packages the five runnable Spring Boot services. Service versions and the Java 21 compatibility decision are recorded in the root README.

## Start order

1. Nacos 3.0.3 standalone on port 8848.
2. Customer service 8071.
3. Technician service on 8072 and 8073.
4. Parts service 8074.
5. Ticket service 8091.
6. Gateway 7000.

Run `.\scripts\start-all.ps1` to apply this order and wait for actuator health. Set the same `FIXFLOW_JWT_SECRET`, `FIXFLOW_GATEWAY_KEY`, and `FIXFLOW_INTERNAL_KEY` for every process. The script supplies local-only values. Each backend service exposes `/actuator/health`.

## Boundaries

Ticket is the booking/lifecycle orchestrator and calls customer, technician, and parts APIs through OpenFeign. The gateway is the only frontend entry point. Provider-owned SQL and workflow states are described in `architecture.md` and `data-and-seed.md`. Internal provider endpoints use `X-Internal-Key`; browser identity comes from JWT claims created at the gateway.

## Service-local settings

- `NACOS_SERVER_ADDR`: defaults to `127.0.0.1:8848`.
- `FIXFLOW_JWT_SECRET`: shared by customer auth and gateway JWT validation.
- `FIXFLOW_GATEWAY_KEY`: shared gateway-to-provider trust key.
- `FIXFLOW_INTERNAL_KEY`: shared Feign-to-provider key for reservation and ledger operations.
- `SERVER_PORT`: technician instance port; defaults to 8072.
- `FIXFLOW_DB_PASSWORD`: optional local H2 password; blank for the isolated demo.

Ticket API contracts and request paths are in `api.md`. Local seeded credentials and demonstration balances are in the root README.
