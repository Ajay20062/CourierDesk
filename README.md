# CourierDesk

## What has and has not been checked
| Part | State |
|---|---|
| React app | 4 tests pass, production build succeeds |
| Flyway SQL, wallet update under concurrency | Run on PostgreSQL 16 |
| ShipmentStatus, Weight, Csv | Compiled and checked with plain javac |
| Spring services, courier adapters, Java tests | **Never compiled** (Maven Central was unreachable) |
| Docker Compose, CI, end-to-end flow | **Not run** |

Expect to fix some compile or configuration errors on the first Maven build.

## Run with Docker
    cp .env.example .env      # then change the values
    docker compose up --build
App: http://localhost · Test mail: http://localhost:8025 · Admin: admin@courierdesk.local / ChangeMe123!

## Run in Eclipse
1. Install JDK 21 and the Spring Tools plugin.
2. File > Import > Maven > Existing Maven Projects > select this folder.
3. Start PostgreSQL, create user `courierdesk` (password `courierdesk`), then run `db/init.sql`.
4. For each application set the profile `local` in Run Configurations.
5. Start: Simulator, Auth, Rate, Tracking, Shipment, Gateway.
6. In `frontend/`: `npm install`, then `npm run dev` (http://localhost:5173).

For emails run Mailpit: `docker run -p 1025:1025 -p 8025:8025 axllent/mailpit`.

## Check
    mvn verify                   # integration tests need Docker
    python3 scripts/proof.py     # TH-1 and TH-2, with everything running

The proof script expects the default admin password. With Docker only the web port is public,
so run it as `python3 scripts/proof.py http://localhost`.

Swagger (Eclipse run): http://localhost:8081/swagger-ui.html (8082, 8083, 8084 likewise).

## Why each pool has its size
- **quote (30):** 10 comparisons at once x 3 couriers. The threads mostly wait on the network.
- **bulk (10, queue 50):** the PRD asks for 10. 100 rows x about 1.3 s / 10 is about 13 s.
  The dispatcher only takes as many rows as the queue can hold.
- **tracking (5):** the PRD asks for 5. At 0.5 s per check that covers about 1,200 shipments per 2 minutes.
- **wallet:** no pool. One conditional UPDATE makes overspending impossible.

## Choices and limits
- Added beyond the PRD: `GET /admin/sellers`, `GET /admin/couriers`, `GET /shipments/summary`.
- TH-3 proof is the tracking log: thread names `track-1` to `track-5`.
- Run one instance of each service; the bulk dispatcher assumes it.
- The simulator keeps bookings in memory, so restarting it loses them.
- Coverage of 70% in the service layer is **not** met yet; add tests and check the JaCoCo report.
- HTTPS deployment is still to do: get a server and domain, then add a TLS certificate to Nginx.
