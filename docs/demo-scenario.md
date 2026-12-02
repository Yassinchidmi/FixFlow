# FixFlow demonstration scenario

Target duration: 5–8 minutes. The steps can be performed live or used as the narration outline for the academic review recording. All visible data comes from the running backend services.

| Time | Role / view | Demonstration |
| --- | --- | --- |
| 0:00–0:35 | Sign-in | Show the role-based sign-in experience and use a seeded account. Briefly mention JWT session persistence and the gateway entry point. |
| 0:35–1:30 | Customer Booking | Select a registered refrigerator, an available date, priority, part, certified technician, and open slot. Show the backend price preview, CNY 60 diagnostic fee, and available balance. |
| 1:30–2:05 | Customer Booking | Submit the request and open its ticket detail. Explain that ticket, slot, part, and payment hold are secured by the ticket service through Feign calls. |
| 2:05–2:40 | Dispatcher Board | Sign in as dispatcher, find the new ticket, review the technician schedule and status, and dispatch the visit. |
| 2:40–3:25 | Technician / Ticket Detail | Sign in as the assigned technician, check in, record diagnosis, and show automatic approval for a quote below CNY 3,000. |
| 3:25–4:05 | Technician / Ticket Detail | Start repair and complete the work. Show the generated invoice, the CNY 60 diagnostic credit, and the 90-day warranty period. |
| 4:05–4:45 | Customer Booking | Choose `FRIDGE_CONTROL` (seeded with zero stock). Submit to create an `AWAITING_PARTS` exception without a scheduled visit or payment hold. |
| 4:45–5:20 | Exception Queue | Review the exception reason and retry action. Explain that resources from a failed booking are released before the exception is retained. |
| 5:20–6:10 | Customer Booking | Sign in as low-balance customer `13900000003`; show the authorization failure for a normal booking and explain the compensation that releases slot and stock. |
| 6:10–7:15 | Admin / Dispatcher Board | Use governance controls to show both technician ports across repeated calls, Sentinel fallback response, quote cache, and an admin markup update published through Nacos. |

## Preparation

1. Build, install frontend dependencies, install Nacos 3.0.3, and start the local services using the root README.
2. Open the Vue console at `http://localhost:5173`. Start with customer `13900000001` and password `FixFlow!23`.
3. Use a refrigerator booking with `FRIDGE_COMPRESSOR` for the main path. Use a separate open appliance for cancellation and exception cases so each step remains demonstrable.
4. The default `FRIDGE_CONTROL` stock is zero; it is ready for the parts exception path.
5. The parts service and Nacos config start with 18% markup. Restore this value after showing the hot-update if needed.
6. If the technician H2 file already has booked windows from a prior session, select another open window or stop all services and reset the generated local slot file after reviewing `docs/data-and-seed.md`.

## Presentation claims

Call the payment flow simulated. Call the slot lock local H2 coordination and Nacos-managed discovery/configuration. State that a failed booking never appears as scheduled when one of its required reservations is missing. Do not describe a local demo key as production security.
