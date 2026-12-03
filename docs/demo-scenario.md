# FixFlow recorded demonstration

Actual recording: approximately 6 minutes 33 seconds, captioned, no spoken narration. All application operations run against live services.

| Approximate time | Segment |
| --- | --- |
| 0:00 | 01 · Service registration |
| 0:28 | 02 · Gateway protection |
| 0:47 | 03 · Customer sign-in |
| 1:04 | 04 · Booking preview |
| 1:29 | 05 · Resources secured |
| 2:09 | Aggregate detail |
| 2:26 | 06 · Dispatch board |
| 2:47 | Dispatch confirmed |
| 3:02 | 07 · Diagnosis and approval |
| 3:24 | 08 · Invoice and warranty |
| 3:51 | 09 · Load balancing |
| 4:08 | 10 · Sentinel protection |
| 4:26 | 11 · Cached pricing |
| 4:45 | 12 · Statements and settlement |
| 5:02 | Administration |
| 5:18 | 13 · Code walkthrough 1/3 |
| 5:36 | 13 · Code walkthrough 2/3 |
| 5:55 | 13 · Code walkthrough 3/3 |

The recording begins with Nacos registration, demonstrates gateway rejection, follows customer booking through dispatcher assignment and technician invoicing, shows three governance probes, then statements/admin and source code.

For a fresh live demo run scripts/run-demo.ps1 -Restart. Use Mia’s LG washer and a free future slot; use the matching technician account. Do not repeatedly run acceptance tests on the same depleted seed inventory.

Additional API tests cover shortage/replenishment, concurrent conflicts, cancellation fees and fault recovery. These checks are documented as tests; they are not all shown in the recording.
