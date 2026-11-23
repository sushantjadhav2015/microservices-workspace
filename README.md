# Microservices Workspace

An extensible local-development starter with Java microservices, Angular micro-frontends, and SQL persistence.

| Layer | Stack |
| --- | --- |
| Backend | Java 25 LTS, Spring Boot 4.2.0, Maven |
| Frontend | Angular 21 LTS, Native Federation 21.2.6, TypeScript |
| Database | PostgreSQL 17, one instance/database per service |
| Routing | Nginx gateway, same-origin API and remote paths |
| Containers | Multi-stage Docker builds and Docker Compose |
| Tests | JUnit/MockMvc, H2 test fallback, Playwright desktop/mobile |

Java's LTS designation applies to Java 25. Spring Boot follows its own release and support lifecycle. Angular and federation versions are deliberately aligned; update them together.

## Open in VS Code

```sh
cd /home/sushant/projects/microservices-workspace
code microservices-workspace.code-workspace
```

The workspace recommends the Java, Spring Boot, Angular, and Docker extensions. Opening it allows VS Code to import the Maven projects.

## Run Everything With Docker

Prerequisites: Docker Engine with a working daemon and Docker Compose v2 or newer. No local Java, Maven, or Node installation is required for this path.

```sh
docker compose config --quiet
docker compose up --build -d --wait
```

Open **http://localhost:8080**. The first build downloads dependencies and builds five application images. To reduce resource usage, prefix the startup command with `COMPOSE_PARALLEL_LIMIT=2`.

The default credentials are development-only. Optional overrides are listed in `.env.example`; Compose reads a local `.env` automatically. Database password changes do not update users inside existing PostgreSQL volumes; change database credentials explicitly when retaining data.

```sh
docker compose ps
docker compose logs -f catalog-service orders-service gateway
docker compose down
```

`down` retains database volumes. **`docker compose down -v` permanently removes this workspace's database data.**

If Docker reports permission denied for `/var/run/docker.sock`, configure Docker access according to your machine's policy and start a new login session. Docker-group membership grants effectively root-level host access. Do not make the socket world-writable.

## Architecture

```text
Browser -> gateway :8080
             |-> shell
             |-> /remotes/catalog/* -> catalog-ui
             |-> /remotes/orders/*  -> orders-ui
             |-> /api/catalog/*    -> catalog-service -> catalog-db
             |-> /api/orders       -> orders-service  -> orders-db
```

```text
backend/
  pom.xml                  Shared build/dependency baseline only
  catalog-service/         Product API and its SQL migrations
  orders-service/          Order API and its SQL migrations
  Dockerfile               Builds one selected service per image
frontend/
  projects/shell/          Navigation and runtime remote loading
  projects/catalog/        Independently built catalog remote
  projects/orders/         Independently built orders remote
  styles.css               Shared visual baseline, bundled at build time
  proxy.conf.json          Local API and remote routing
  e2e/                     Browser tests
infra/nginx/               Docker gateway routing
compose.yaml              Local infrastructure and application services
```

The shell loads the remotes using `projects/shell/public/federation.manifest.json`. These are genuine separately built frontend applications, not feature modules compiled into the shell. Shared Angular packages are version-checked singletons. Keep compatible Angular versions across all remotes.

Each backend owns its database, credentials, migrations, and executable JAR. There are no shared tables or cross-service database joins. Compose service names provide local service discovery, so a registry is not needed for this starter.

The examples intentionally remain independent: orders contain a customer, description, and quantity, not a catalog-backed checkout. Add API contracts or events when introducing cross-service workflows; do not connect one service directly to another service's database.

## Local Development With PostgreSQL

Prerequisites: Java 25, Maven 3.9+, Node 24, and working Docker access for databases.

```sh
docker compose up -d catalog-db orders-db
npm --prefix frontend ci
```

Run each command in a separate terminal from the workspace root:

```sh
mvn -f backend/catalog-service/pom.xml spring-boot:run
mvn -f backend/orders-service/pom.xml spring-boot:run
npm --prefix frontend start
```

Open **http://localhost:4200**. The remotes also run independently at ports 4201 and 4202. Angular's development proxy routes APIs to ports 8081 and 8082. It also forwards remote manifests and JavaScript through the shell origin.

| Process | Default local address |
| --- | --- |
| Shell | http://localhost:4200 |
| Catalog remote | http://localhost:4201 |
| Orders remote | http://localhost:4202 |
| Catalog API | http://localhost:8081/api/catalog/products |
| Orders API | http://localhost:8082/api/orders |
| Catalog PostgreSQL | localhost:5433, database/user `catalog` |
| Orders PostgreSQL | localhost:5434, database/user `orders` |

For custom credentials or ports, set `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `SERVER_PORT` per service and adjust the frontend proxy. Host-run Java processes do not automatically read Compose's `.env` file.

### Temporary Preview Without Docker

The generated production JARs do not include H2. Maven's `test-run` goal can use H2 from the test classpath for a temporary preview:

```sh
make preview-catalog
make preview-orders
make frontend-dev
```

Run these in separate terminals. Data is lost when the backend processes stop. This is a testing fallback, not PostgreSQL and not production storage.

On the original machine, a local JDK was installed in `.tools/jdk-25` without changing system Java. From the workspace root, use `export JAVA_HOME="$PWD/.tools/jdk-25"` before Maven commands. That ignored directory is not part of source control; other machines need their own Java 25 installation.

## API

| Method | Path | Behavior |
| --- | --- | --- |
| GET | `/api/catalog/products` | List products, newest first |
| GET | `/api/catalog/products/{id}` | Read a product, or 404 |
| POST | `/api/catalog/products` | Create `{ "name": "Headphones", "price": 49.95 }` |
| GET | `/api/orders` | List orders, newest first |
| GET | `/api/orders/{id}` | Read an order, or 404 |
| POST | `/api/orders` | Create `{ "customer": "Alex", "description": "Office equipment", "quantity": 2 }` |

Create operations return `201` with the new resource and a `Location` header. Invalid payloads return `400`. Each backend exposes `/actuator/health` for internal health checks; the gateway does not publish Actuator routes. Schemas are created by Flyway, not by automatic ORM schema updates.

## Verification

```sh
mvn -B -ntp -f backend/pom.xml verify
npm --prefix frontend run build
docker compose config --quiet
```

For browser tests, start the stack first, then:

```sh
cd frontend
npx playwright install chromium
npm run test:e2e
```

The default browser test URL is `http://localhost:4200`. For Docker use `BASE_URL=http://localhost:8080 npm run test:e2e`. An installed Chrome can be used with `PLAYWRIGHT_CHANNEL=chrome npm run test:e2e`.

API tests default to isolated in-memory H2 databases and apply the real migration files. To run a service's API tests on PostgreSQL, supply a **disposable test database**:

```sh
TEST_DB_URL=jdbc:postgresql://localhost:5433/catalog_test \
TEST_DB_USER=catalog TEST_DB_PASSWORD=catalog-local-only \
mvn -f backend/pom.xml -pl catalog-service -am test
```

Create that test database first; tests intentionally add uniquely named records. Never point tests at production. Repeat for orders with its own test database. H2 tests do not certify PostgreSQL-specific behavior.

GitHub Actions builds the Docker stack, runs API tests within image builds, and runs browser tests against PostgreSQL through the Nginx gateway. The workflow has been added but has not yet run on GitHub.

## Add Another Backend Service

1. Add `backend/<name>-service` with a child POM inheriting `com.workspace:backend`. Include the Spring Boot Maven plugin.
2. Use a separate Java package and `@SpringBootApplication` entry point. Keep domain logic, repository code, configuration, and tests inside that service.
3. Register the module in `backend/pom.xml`. Add versioned SQL migrations under the service's `src/main/resources/db/migration`; never edit an already-applied migration.
4. Add a Compose service using `backend/Dockerfile` with `SERVICE: <name>-service`. Give it its own PostgreSQL database, credentials, volume, and health dependency.
5. Add its public route to `infra/nginx/gateway.conf` and `frontend/proxy.conf.json`.
6. Build independently using `mvn -f backend/pom.xml -pl <name>-service -am verify` and `docker compose build <name>-service`.

The parent POM is a build baseline, not a shared business-logic library. Introduce service-to-service HTTP or asynchronous messaging only when the business workflow needs it.

## Add Another Angular Micro-Frontend

From `frontend/`, for example:

```sh
npx ng generate application billing --routing --style css --ssr=false --skip-tests
npx ng generate @angular-architects/native-federation:init --project billing --port 4203 --type remote
```

1. Implement the remote's standalone component and expose it in `projects/billing/federation.config.js`. The existing remotes expose `./Component`, exporting `App`.
2. Add `"billing": "/remotes/billing/remoteEntry.json"` to the shell manifest. Recheck the existing entries after running schematics; generated defaults may not match the gateway paths.
3. Add a shell route using `loadRemoteModule('billing', './Component')` and a navigation link. Keep the unavailable-component fallback.
4. Add the remote proxy to `proxy.conf.json`, and configure the new app's `serve-original.options.proxyConfig` for local API access.
5. Add a Compose frontend service using `APP: billing`, a gateway `/remotes/billing/` route that strips the prefix, and a gateway startup dependency.
6. Add the app to the root frontend start/build scripts. Import the visual baseline from its global stylesheet and register any standalone HTTP providers.
7. Verify using `npx ng build billing` and extend the browser tests. Subsequent remote-only releases can rebuild/redeploy `billing-ui` without rebuilding the shell if the route and exposed contract stay unchanged.

## Before Production

This is a local starter, not a production security baseline. There is no authentication, authorization, checkout, payment processing, pagination, or distributed transaction handling. Add OIDC/JWT protection, TLS, secret management, least-privilege database roles, rate limiting, observability, backup/restore procedures, and deployment-specific resource limits before exposing it publicly. Replace development credentials and pin container images to reviewed digests in a deployment pipeline.

Compose publishes only loopback ports; backend and frontend application containers are reached through the gateway. Google Fonts and the sample Unsplash image require external network access; self-host those assets where needed.