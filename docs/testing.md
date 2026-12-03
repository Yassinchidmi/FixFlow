# Reproduce the integrated checks

Verified on this Windows laptop on 3 December 2026 with Java 21 and Chrome. Results and limits are in `verification-report.md`.

## Build

```powershell
.\scripts\build.ps1
```

This runs `mvn clean verify`, `npm ci`, and the frontend production build. There are 4 parts-service tests and 4 ticket-recovery tests. Modules without tests are not counted as tested modules.

## Live API, browser and recovery checks

Use a fresh complete demo session because tests mutate stock, accounts and tickets. Do not repeat the API suite on depleted inventory.

```powershell
.\scripts\run-demo.ps1 -Restart
node scripts/verify-api.mjs
node scripts/verify-recovery.mjs
Set-Location front-end
npm.cmd run test:ui
node tests/verify-admin.cjs
```

Install Google Chrome in its normal Windows location. `npm ci` installs Playwright; tests use installed Chrome. `PLAYWRIGHT_MODULE` can override its module location. `FIXFLOW_API_URL` and `FIXFLOW_UI_URL` override base URLs.

The recovery test starts its own ticket process on 18091 and HTTP proxy on 18074. It uses ticket IDs beginning at 8,000,000 and stops its helpers afterward. It commits a part reservation, drops the response, rejects the first cleanup, and verifies automatic restoration of stock, slot and balance.

Evidence is under `logs/`: API JSON, fault JSON, UI JSON and screenshots. Browser viewports: 1440, 1024, 768, 390, 320 and 844x390 landscape. Admin dialog: 1440, 768, 390 and 320. Tests check page overflow and uncaught browser errors.

## Troubleshooting

- Check `java -version`, `mvn -version`, and `node --version` when a command is missing.
- Nacos API is 8848; its 3.x console is 8080. Wait for readiness first.
- Each Spring process exposes `/actuator/health`; inspect its log/error log under `logs/`.
- `stop-all.ps1` validates process command identity and preserves unrelated Java processes.
- A full restart resets memory data and selects a new shared technician store. Older stores remain intact.
- Browser 401 means sign in again. Another role's forbidden mutation is expected.
- The Vite chunk-size advisory does not prevent a successful build. Element Plus could be split further for production distribution.

No clean second laptop, Firefox, Safari, native mobile device, all-endpoint stress test, or 90-day real-time soak was tested. Performance results are the documented local sample only.
