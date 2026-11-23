# Validation Results

Validated locally on 2026-11-23.

| Check | Result | Evidence |
| --- | --- | --- |
| Java 25 Maven verify | PASS, exit 0 | 6 API tests; both executable JARs built |
| Angular production builds | PASS, exit 0 | Shell, catalog, orders |
| Compose configuration | PASS, exit 0 | Eight service definitions validated |
| Backend startup | PASS | Both services started on Java 25 with H2; both Flyway migrations applied |
| Playwright | PASS, exit 0 | 10 tests: 5 journeys each on desktop and mobile |
| Visual checks | PASS | Desktop catalog and mobile orders screenshots reviewed; no document horizontal overflow; sample image loaded |
| Docker images / Nginx / PostgreSQL runtime | UNVERIFIED | Docker daemon access denied |

## Environment And Scope

- Node 24.20.0; npm 12.0.2; Maven 3.9.12; workspace-local Temurin Java 25.
- `docker info` failed with `permission denied while trying to connect to the docker API at unix:///var/run/docker.sock`.
- Browser validation used installed Chrome (`PLAYWRIGHT_CHANNEL=chrome`) against Angular dev servers and real Java APIs with test-only H2 databases.
- Browser journeys: create and reload a product; navigate, create and reload an order; reject invalid API input; recover from an API outage; keep shell navigation usable when a remote is missing.
- API tests exercise real HTTP controller/validation behavior through MockMvc and real JDBC repositories with H2. They verify created resource locations, list/read persistence, invalid input, and 404 responses.
- H2 does not certify PostgreSQL driver behavior, UUID/timestamp fidelity, PostgreSQL constraints, concurrency, or volume persistence across container restarts.
- The added GitHub Actions workflow targets the Docker/PostgreSQL stack but has not yet been executed.
- Authentication is deliberately outside the starter's scope and is not tested.

## Reproduce

See the README for startup commands, PostgreSQL test overrides, and browser test configuration. Surefire reports are in each backend module's `target/surefire-reports`. Browser results, traces on failure, and screenshots are under `frontend/test-results`; the HTML report is under `frontend/playwright-report`.

Overall: local builds and H2-backed browser flows passed. Docker/PostgreSQL deployment validation remains pending Docker daemon access.