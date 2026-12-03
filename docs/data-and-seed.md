# Database and demonstration data

Each service creates its own schema on startup with its bundled `schema.sql`. MyBatis-Plus maps the service's Java entities to that service-owned H2 database. There is no shared SQL database and no cross-service foreign key; the ticket aggregate reads current provider data over Feign.

| Service | Tables | Storage |
| --- | --- | --- |
| Customer | `customer_account`, `customer_address`, `registered_appliance`, `authorisation` | H2 memory; BCrypt password hashes |
| Technician | `technician`, `dispatch_slot` | H2 file in `data/session-<timestamp>/fixflow_technician`; the two local instances share it with H2 `AUTO_SERVER` |
| Parts | `part_item`, `part_reservation` | H2 memory |
| Ticket | `repair_ticket`, `ticket_event`, `ticket_invoice`, `technician_settlement` | H2 memory |

The ticket table has unique ticket number, idempotency key, and nullable `active_appliance_id` constraints. The active appliance value is cleared on invoice/close/cancel/rejection so a later repair may be booked. The technician slot table has a unique `(technician_id, work_date, time_window)` key. Parts stock changes use conditional SQL updates so concurrent reservations cannot drive available stock below zero.

## Seeds

`CustomerSeedData`, `TechnicianSeedData`, and `PartsSeedData` own deterministic demo data. They seed only when their table is empty. The three technicians cover Zone A / Zone B and refrigeration, laundry, and kitchen categories. Each day includes six reservable windows per technician.

| Record | Values useful in the demonstration |
| --- | --- |
| Customer `13900000001` | CNY 2,400 balance; two appliances in Zone A |
| Customer `13900000002` | CNY 6,800 balance; kitchen appliance in Zone B |
| Customer `13900000003` | CNY 120 balance; low-balance scenario |
| Property manager `13900000004` | CNY 5,000 balance; Zone B |
| Dispatcher `13800000001`, Admin `13800000002` | Operations access |
| Technicians `13700000001`–`13700000003` | Alex Rivera, Jordan Wu, Sam Patel |
| `FRIDGE_CONTROL` | CNY 185 base; zero available units for the out-of-stock exception |
| `FRIDGE_COMPRESSOR` | CNY 420 base; two available units for the standard booking |

All seeded passwords are `FixFlow!23`. The parts list and test balances are simulated academic data only. The initial price markup is 18% and is held in service configuration with Nacos refresh support.

Customer, parts and ticket data reset when their processes restart. Use a full demo restart for consistency. Each full start creates a new shared technician directory and records it in run/data-directory.txt. Older directories and the original database are preserved. Do not delete any database while a service is running.

Technician scheduling extends the next 15 days on startup and nightly. Catalog edits/receipts last for the parts-service session. Nacos markup persists independently and can override the default 18 percent on later startup.
