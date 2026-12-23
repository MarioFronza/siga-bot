# Architecture

How siga-bot is built: the stack, the server layers, the apps, the grade sync and the database. The HTTP contract lives in [api.md](api.md), and CI, releases and deploys in [deployment.md](deployment.md).

## Technologies

- Kotlin 2.4, Java 25
- Ktor 3 server and client, kotlinx.serialization
- Arrow SuspendApp for startup and graceful shutdown
- PostgreSQL with jOOQ, Flyway and HikariCP
- Jsoup for scraping SIGA
- JWT auth (Ktor auth-jwt over auth0 java-jwt), BCrypt passwords
- Micrometer with Prometheus
- OneSignal for push notifications
- Kotest + MockK for tests
- Gradle, Docker Compose
- Compose Multiplatform for the Android, iOS, desktop and web apps

## Server layers

The server follows the clean architecture layout of [FC3 admin catalogo](https://github.com/devfullcycle/FC3-admin-catalogo-de-videos-java), in Kotlin with Arrow instead of Spring. It is split into three Gradle modules, and each one only sees the modules to its left:

```
server/domain  <-  server/application  <-  server/infrastructure
```

- `server/domain` holds one package per aggregate: `user`, `session`, `enrollment`, `notification`, `institution`, `period` and `sync`. Each one has its entities (`Entity`, `AggregateRoot` and a typed `Identifier`), its value objects, its validators and the `XxxGateway` interfaces the rest of the system talks to. Validation runs with Arrow `Raise`: a `Notification` collects every `Error` of every `Validator`, and `ThrowsValidationHandler` fails on the first one. Domain errors are typed values under `exceptions`, never exceptions. The module depends on nothing but Kotlin and Arrow.
- `server/application` holds one folder per use case, such as `user/create` or `sync/run`. Each folder has a `Command`, an `Output` with `from(...)`, an abstract `XxxUseCase` built on `UseCase`, `UnitUseCase` or `NullaryUseCase`, and a `DefaultXxxUseCase`. A use case that can fail returns an Arrow `Either` of the domain error and its output. The module depends only on the domain, Arrow, coroutines and SLF4J.
- `server/infrastructure` implements the gateways per aggregate: `UserPostgresGateway` and its siblings with jOOQ, `SigaAcademicSystemGateway` over the SIGA scraper in `enrollment/siga`, `OneSignalPushGateway` over the OneSignal client and `JwtAccessTokenGateway`. `services` holds the crypto and metrics adapters. The HTTP side lives in `api`: one `XxxAPI` with the routes per aggregate, one `XxxController` that calls one use case per route, `GlobalExceptionHandler` for the RFC 9457 problems, and `<aggregate>/presenters` to turn an `Output` into the `shared/api` response. `configuration` wires everything by hand, with no DI framework: `usecases/XxxUseCaseConfig`, `AppConfig`, `SecurityConfig`, `JsonConfig`, `properties/Settings` and the workers. `Main.kt` only starts the resource scope.

Request and response models stay in `shared/api`, so the apps and the server share one contract. `ArchitectureTest` enforces the layout with Konsist.

## Apps

`app/` holds one Compose Multiplatform app for Android, iOS, desktop and web. `app/shared` has the screens and ViewModels and talks to the server through `shared/api`. The Android app needs the Android SDK (compileSdk 37.1), and the iOS app needs a Mac with Xcode.

The screens follow the [agis design system](https://github.com/MarioFronza/agis-ux). `app/shared/.../design` holds its theme: the color roles of `tokens.json` for light and dark, Roboto bundled as a compose resource so every platform renders the same type, and the spacing and radius scales.

The Android app receives pushes through OneSignal. After sign in it logs the device in under the user id the server sends to OneSignal, and asks for the notification permission on Android 13 and later. It uses the same OneSignal app as the legacy app, and `ONESIGNAL_APP_ID` or `-PoneSignalAppId` points it at another one. Desktop, web and iOS do not receive pushes yet.

The server ships the web app. Building `server/infrastructure` compiles the production wasm bundle into its resources, and the server serves it at `/`, so the image is still one deployable and the app calls the API on its own origin. Any path outside `/api`, `/health` and `/metrics` answers with `index.html`, so a deep link opens the app on that screen. Unknown `/api` paths still answer a problem `404`.

## Tests

`./gradlew test` runs every test. Tests that need Docker are tagged. The use case integration tests (`XxxUseCaseIT`) and the gateway tests are tagged `IntegrationTest`, and the end-to-end tests under `e2e/`, which drive the whole server through `SigaBotClient`, are tagged `E2ETest`. CI runs all of them. For a fast unit run, leave them out:

```bash
./gradlew test -Pkotest.tags='!IntegrationTest & !E2ETest'
```

## Grade sync

Every student has a row in `sync_jobs` with the time of their next sync. Each instance keeps 8 sync slots. Every 5 seconds it claims as many due jobs as it has free slots, with `FOR UPDATE SKIP LOCKED` and a 10-minute lease, and syncs each one on a virtual thread. A slow SIGA answer holds only its own slot, and the others keep claiming work. Running several instances is safe, because a job claimed by one is invisible to the others until its lease ends.

Each sync logs into SIGA with the student's stored credential, decrypted only for that call, reads the semester results and the partial grades of every subject, and saves the enrollments that changed. A new final grade, or a newly graded assessment, creates a notification and a push in the same transaction.

- A successful sync schedules the next one an hour later, which spreads the load across the hour instead of hitting SIGA at the top of it.
- A failed sync retries after 5 minutes, doubling up to 6 hours, and keeps the reason in `last_error_reason`: `SIGA_UNAVAILABLE`, `SIGA_CHANGED` or `UNKNOWN`. The exception message goes to the logs only.
- A rejected SIGA credential (`INVALID_CREDENTIAL`) does not retry, because repeated logins with a wrong password can lock the student's SIGA account. The job stays paused until the student sends a new credential with `PUT /api/v1/me/siga-credential`.
- A new student is synced within a minute of signing up.
- A sync the student asks for with `POST /api/v1/me/syncs` is stored on the same job with its scope and runs on the next poll, under the same slots and lease. A request made while that student's sync is running is kept for the next run.

Pushes go through an outbox. New-grade and admin messages are written in the same transaction as the data they describe. Every 10 seconds each instance claims up to 50 pending pushes with `FOR UPDATE SKIP LOCKED` and a 5-minute lease, so two instances never send the same push. A failed push retries after 30 seconds, doubling up to an hour, for up to 10 attempts (about 4.5 hours). A OneSignal outage no longer loses pushes, and nothing is sent for data that was rolled back. Delivery is at least once: a crash between OneSignal accepting a push and marking it delivered sends it again.

Prometheus metrics, served at `GET /metrics`: `siga_sync_duration_seconds`, `siga_sync_failures_total{reason}`, `siga_sync_queue_due` and `siga_outbox_pending`. A failure is counted under the same reason the sync status reports: `INVALID_CREDENTIAL`, `SIGA_UNAVAILABLE`, `SIGA_CHANGED` or `UNKNOWN`.

## Database

[Flyway](https://documentation.red-gate.com/flyway) creates and migrates the schema on startup from `server/infrastructure/src/main/resources/db/migration`, and the build generates the [jOOQ](https://www.jooq.org) classes from those same migrations. It applies them to a throwaway Postgres 18 container, so a query that no longer matches the schema fails to compile. Building `infrastructure` therefore needs Docker, the same as its tests. The generation is skipped while the migrations are unchanged.

- Add a new `V<n>__<description>.sql` for every schema change. Never edit a migration that already ran, because Flyway checks their checksums.
- `./gradlew test` runs the repository tests against a throwaway Postgres 18 through Testcontainers, so Docker must be running.
- Flyway only takes over an empty database. It refuses to start on a schema created before it, with `Found non-empty schema(s) "public" but no schema history table`.

Back up and restore Postgres:

```bash
docker exec <db-container> pg_dump -U sigabot sigabot > siga-bot.sql
docker exec -i <db-container> psql -U sigabot sigabot < siga-bot.sql
```
