# siga-bot

A small bot that logs into [SIGA](https://siga.udesc.br) (UDESC's academic system) on behalf of a student, scrapes their semester grades, stores them, and sends a push notification when a new grade shows up. A background job re-checks every registered student every hour.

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

## Architecture

The server follows the clean architecture layout of [FC3 admin catalogo](https://github.com/devfullcycle/FC3-admin-catalogo-de-videos-java), in Kotlin with Arrow instead of Spring. It is split into three Gradle modules, and each one only sees the modules to its left:

```
server/domain  <-  server/application  <-  server/infrastructure
```

- `server/domain` holds one package per aggregate: `user`, `session`, `enrollment`, `notification`, `institution`, `period` and `sync`. Each one has its entities (`Entity`, `AggregateRoot` and a typed `Identifier`), its value objects, its validators and the `XxxGateway` interfaces the rest of the system talks to. Validation runs with Arrow `Raise`: a `Notification` collects every `Error` of every `Validator`, and `ThrowsValidationHandler` fails on the first one. Domain errors are typed values under `exceptions`, never exceptions. The module depends on nothing but Kotlin and Arrow.
- `server/application` holds one folder per use case, such as `user/create` or `sync/run`. Each folder has a `Command`, an `Output` with `from(...)`, an abstract `XxxUseCase` built on `UseCase`, `UnitUseCase` or `NullaryUseCase`, and a `DefaultXxxUseCase`. A use case that can fail returns an Arrow `Either` of the domain error and its output. The module depends only on the domain, Arrow, coroutines and SLF4J.
- `server/infrastructure` implements the gateways per aggregate: `UserPostgresGateway` and its siblings with jOOQ, `SigaAcademicSystemGateway` over the SIGA scraper in `enrollment/siga`, `OneSignalPushGateway` over the OneSignal client and `JwtAccessTokenGateway`. `services` holds the crypto and metrics adapters. The HTTP side lives in `api`: one `XxxAPI` with the routes per aggregate, one `XxxController` that calls one use case per route, `GlobalExceptionHandler` for the RFC 9457 problems, and `<aggregate>/presenters` to turn an `Output` into the `shared/api` response. `configuration` wires everything by hand, with no DI framework: `usecases/XxxUseCaseConfig`, `AppConfig`, `SecurityConfig`, `JsonConfig`, `properties/Settings` and the workers. `Main.kt` only starts the resource scope.

Request and response models stay in `shared/api`, so the apps and the server share one contract. `ArchitectureTest` enforces the layout with Konsist.

## Running

Copy the env template and fill in the secrets:

```bash
cp .env.example .env
```

| Variable | Description |
| --- | --- |
| `DATASOURCE_USERNAME` / `DATASOURCE_PASSWORD` | Postgres credentials |
| `JWT_SECRET` | at least 32 bytes, e.g. `openssl rand -base64 48` |
| `SECRETKEY` | exactly 32 chars, used to encrypt SIGA credentials, e.g. `openssl rand -hex 16` |
| `ONESIGNAL_APIKEY` | OneSignal REST API key |
| `ADMIN_EMAILS` | optional, comma-separated. Listed users get the `ADMIN` role at startup, and listed emails get it at sign-up |
| `SMTP_HOST` / `SMTP_PORT` / `SMTP_USERNAME` / `SMTP_PASSWORD` / `SMTP_FROM` | optional. The SMTP server that sends password reset emails. `SMTP_PORT` defaults to `587` with STARTTLS, and `465` uses implicit TLS. Any provider works. Without `SMTP_HOST` a reset request still answers `202`, and the server only logs that no email was sent |
| `PUBLIC_URL` | required with `SMTP_HOST`. The address the app is served at, e.g. `https://siga.example.com`, used to build the reset link |
| `SIGA_YEAR` / `SIGA_TERM` | optional. By default the hourly job syncs the most recent period SIGA lists, so nothing changes across a semester boundary. Set both to pin a period, e.g. `2026` / `1` |

With Docker Compose, after building the distribution the image packages:

```bash
./gradlew :server:infrastructure:distTar
docker compose up --build
```

The API listens on `http://localhost:8080`.

Without the app container (needs Java 25 and a running Postgres):

```bash
export $(grep -v '^#' .env | xargs)
export DATASOURCE_URL=jdbc:postgresql://localhost:5432/sigabot
./gradlew :server:infrastructure:installDist
server/infrastructure/build/install/siga-bot/bin/siga-bot
```

Run the tests:

```bash
./gradlew test
```

Tests that need Docker are tagged. The use case integration tests (`XxxUseCaseIT`) and the gateway tests are tagged `IntegrationTest`, and the end-to-end tests under `e2e/`, which drive the whole server through `SigaBotClient`, are tagged `E2ETest`. CI runs all of them. For a fast unit run, leave them out:

```bash
./gradlew test -Pkotest.tags='!IntegrationTest & !E2ETest'
```

## Apps

`app/` holds one Compose Multiplatform app for Android, iOS, desktop and web. `app/shared` has the screens and ViewModels and talks to the server through `shared/api`. The Android app needs the Android SDK (compileSdk 37.1), and the iOS app needs a Mac with Xcode.

The screens follow the [agis design system](https://github.com/MarioFronza/agis-ux). `app/shared/.../design` holds its theme: the color roles of `tokens.json` for light and dark, Roboto bundled as a compose resource so every platform renders the same type, and the spacing and radius scales.

```bash
./gradlew :app:androidApp:installDebug
./gradlew :app:desktopApp:run
./gradlew :app:webApp:wasmJsBrowserDevelopmentRun
```

For iOS, open `app/iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme. Its build phase compiles the shared framework with Gradle.

By default the apps call `http://10.0.2.2:8080` on the Android emulator, which is the host machine, `http://localhost:8080` on desktop and iOS, and their own origin on the web. Point every app at another server with `-PapiUrl`:

```bash
./gradlew :app:androidApp:installDebug -PapiUrl=https://siga.example.com
```

The Android app receives pushes through OneSignal. After sign in it logs the device in under the user id the server sends to OneSignal, and asks for the notification permission on Android 13 and later. It uses the same OneSignal app as the legacy app, and `ONESIGNAL_APP_ID` or `-PoneSignalAppId` points it at another one. Desktop, web and iOS do not receive pushes yet.

The server ships the web app. Building `server/infrastructure` compiles the production wasm bundle into its resources, and the server serves it at `/`, so the image is still one deployable and the app calls the API on its own origin. Any path outside `/api`, `/health` and `/metrics` answers with `index.html`, so a deep link opens the app on that screen. Unknown `/api` paths still answer a problem `404`.

### Installing

Each release attaches the apps to its [GitHub release](https://github.com/MarioFronza/siga-bot/releases/latest), all pointed at `https://siga.mariofronza.dev`:

- Android: download `siga-bot-vX.Y.Z.apk` on the phone and open it. Android asks once to allow installs from that source.
- Linux: `sudo apt install ./siga-bot_X.Y.Z_amd64.deb`.
- macOS: open `siga-bot-X.Y.Z.dmg` and drag the app to Applications. The package is not notarized, so the first launch needs right click, Open.
- Windows: run `siga-bot-X.Y.Z.msi`.

## Release

Every pull request runs the Gradle build and tests, builds the Docker image, scans it with Trivy (failing on fixable `HIGH` or `CRITICAL` vulnerabilities), and starts it against Postgres 18, failing unless the container reports `healthy`. It also checks that the title follows [Conventional Commits](https://www.conventionalcommits.org), because the squash commit title drives the release. All of these checks must pass before merging into `main`.

After the same checks pass on `main`, every push publishes `mariofronza/siga-bot:sha-<short>` to Docker Hub.

Releases come from [release-please](https://github.com/googleapis/release-please). Each push to `main` opens or updates a `chore(main): release X.Y.Z` pull request, with the version bump and `CHANGELOG.md` derived from the conventional commits since the last release. Merging that pull request creates the `vX.Y.Z` tag and GitHub release, and the tag publishes `:X.Y.Z`, `:X.Y` and `:latest`, so `latest` always points at the newest release.

Dependabot opens weekly pull requests for Gradle dependencies, the Docker base image and GitHub Actions. Dependency bumps use `fix(deps)` titles, so merging one ships a patch release.

The workflow needs a `DOCKERHUB_USERNAME` variable plus `DOCKERHUB_TOKEN` and `RELEASE_PLEASE_TOKEN` secrets in the repository settings. `RELEASE_PLEASE_TOKEN` is a fine-grained token for this repository with read and write access to contents and pull requests. The default `GITHUB_TOKEN` does not work here because pull requests and tags it creates do not trigger the `build` check or the image publish.

The apps take their version from `.release-please-manifest.json`, so they ship with the same `X.Y.Z` as the image. On the `vX.Y.Z` tag, CI builds a signed APK and the `.deb`, `.dmg` and `.msi` packages on Linux, macOS and Windows runners, and uploads them to that release. The APK needs these secrets, the same ones the legacy Android app used:

| Secret | Description |
| --- | --- |
| `SIGNING_KEYSTORE_BASE64` | release keystore, `base64 -w0 release.jks` |
| `SIGNING_STORE_PASSWORD` / `SIGNING_KEY_PASSWORD` | keystore and key passwords |
| `SIGNING_KEY_ALIAS` | key alias inside the keystore |

Keep a backup of the keystore. Android only installs an update signed with the same key, so losing it means uninstalling the app to get a new version. Without the `SIGNING_KEYSTORE` variable, `assembleRelease` builds an unsigned APK, so local builds need no keystore.

To roll back, run the previous `X.Y.Z` tag against the same database.

## Running the published image

The image needs the variables above plus `DATASOURCE_URL` pointing at Postgres. It listens on `8080` and reports readiness through `/health/ready`, which also checks the database, so `docker ps` shows `healthy` once it can serve.

```bash
docker run -d --name siga-bot --restart unless-stopped --env-file .env \
  -e DATASOURCE_URL=jdbc:postgresql://<db-host>:5432/sigabot \
  -p 8080:8080 mariofronza/siga-bot:latest
```

[Watchtower](https://containrrr.dev/watchtower/) on the same host picks up each new `latest` and restarts the container, so merging a release pull request is the whole deploy.

If a variable is missing, the container stops with `Missing required environment variables: ...`.

To expose it over HTTPS, point a Cloudflare Tunnel route at `http://<host>:8080`.

## Grade sync

Every student has a row in `sync_jobs` with the time of their next sync. Each instance keeps 8 sync slots. Every 5 seconds it claims as many due jobs as it has free slots, with `FOR UPDATE SKIP LOCKED` and a 10-minute lease, and syncs each one on a virtual thread. A slow SIGA answer holds only its own slot, and the others keep claiming work. Running several instances is safe, because a job claimed by one is invisible to the others until its lease ends.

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

## Endpoints

The API is versioned in the path, under `/api/v1`. A version the server does not serve answers `400`. Protected routes need `Authorization: Bearer <accessToken>`. Access tokens last 10 minutes. Refresh tokens are opaque, stored only as a SHA-256 hash, and rotate on every refresh with a 30-day lifetime. Sign-up, login, refresh, `POST /me/syncs` and `PUT /me/siga-credential` are each limited to 10 requests per minute per client address. Going over answers `429` with `Retry-After` in seconds. Behind a reverse proxy on a private network, the address comes from `X-Forwarded-For`.

The OpenAPI contract is served at `GET /api/v1/openapi.json`. It is written by hand in `server/infrastructure/src/main/resources/openapi.json`, and a test fails when a route is missing from it or it lists a route the server does not have.

Errors follow [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) and come as `application/problem+json`. A conflict says which field it is about:

```json
{
  "type": "urn:siga-bot:problem:email-already-registered",
  "status": 409,
  "title": "Conflict",
  "detail": "User already exists",
  "instance": "/api/v1/users",
  "field": "email"
}
```

The SIGA credential conflict uses `urn:siga-bot:problem:siga-credential-already-registered` and `"field": "cpf"`. An invalid body answers `400` with every failing field:

```json
{
  "status": 400,
  "title": "Bad Request",
  "detail": "Invalid request content.",
  "instance": "/api/v1/users",
  "errors": [
    { "field": "email", "message": "must be a well-formed email address" },
    { "field": "sigaCredential.cpf", "message": "must not be blank" }
  ]
}
```

A rate-limited request answers `429` with `Retry-After: <seconds>` and a problem body.

| Route | Access | Purpose |
|---|---|---|
| `GET /health/live`, `/health/ready` | public | container probes, outside the versioned API |
| `GET /metrics` | public | metrics for Prometheus |
| `POST /api/v1/users` | public | sign up |
| `POST /api/v1/sessions` | public | log in |
| `POST /api/v1/sessions/refresh` | public | trade a refresh token for new tokens |
| `POST /api/v1/sessions/revoke` | public | log out |
| `POST /api/v1/password-resets` | public | email a link to set a new password |
| `PUT /api/v1/password-resets/{token}` | public | set a new password from that link |
| `GET /api/v1/me` | authenticated | the signed-in user |
| `DELETE /api/v1/me` | authenticated | delete the account with `{ "password" }`, signing every device out; a wrong password answers `403` on `password` |
| `GET /api/v1/me/terms` | `STUDENT` | terms with grades, newest first |
| `GET /api/v1/me/terms/{year}/{term}/enrollments` | `STUDENT` | stored grades of a term |
| `POST /api/v1/me/syncs` | `STUDENT` | ask for a sync, answered `202` |
| `GET /api/v1/me/sync` | `STUDENT` | sync status |
| `PUT /api/v1/me/siga-credential` | `STUDENT` | replace the SIGA credential |
| `GET /api/v1/me/notifications` | authenticated | the user's notifications, paginated |
| `GET /api/v1/users?query=` | `ADMIN` | search users by email or name, paginated |
| `POST /api/v1/notifications` | `ADMIN` | push a message to every device and store it for every active user |
| `POST /api/v1/users/{id}/notifications` | `ADMIN` | push a message to one user and store it |

### `POST /api/v1/users`

```json
{
  "email": "student@example.com",
  "password": "app-password",
  "sigaCredential": {
    "cpf": "00000000000",
    "password": "siga-password"
  }
}
```

Response `201` with `Location: /api/v1/me`:

```json
{ "id": "01a1f973-13ad-7a5c-80df-bf421ada5df1", "email": "student@example.com", "fullName": "", "roles": ["STUDENT"] }
```

`id` is the public user id, a UUIDv7. The email is stored in lowercase, and a CPF can only be registered once, whatever its formatting. Both duplicates answer `409` with the `field`, and an invalid body answers `400` with `errors`. `fullName` stays empty until the first sync reads it from SIGA. `GET /api/v1/me` returns the same shape, and `roles` tells the app whether to show admin features.

### `POST /api/v1/sessions`

```json
{ "email": "student@example.com", "password": "app-password" }
```

Response `200` (`401` on wrong credentials):

```json
{ "accessToken": "eyJ...", "refreshToken": "q1Vb...", "userId": "01a1f973-13ad-7a5c-80df-bf421ada5df1" }
```

The app registers `userId` as the OneSignal external user id, which is how user notifications and new-grade pushes reach the device.

### `POST /api/v1/sessions/refresh`

```json
{ "refreshToken": "q1Vb..." }
```

Response `200` has the same body as `/sessions`, with a new refresh token. The one sent is spent: using it again revokes the whole session, so a stolen token works at most until its owner refreshes. It answers `401` for an unknown, expired, reused or revoked token.

### `POST /api/v1/sessions/revoke`

Logs out. Same body as `/sessions/refresh`. It answers `204` and revokes every refresh token of that session.

### `POST /api/v1/password-resets`

```json
{ "email": "ana@edu.udesc.br" }
```

Response `202`, whether or not the email is registered, so the answer never tells who has an account. A registered address gets an email with a single-use link to `{PUBLIC_URL}/reset-password?token=...`, valid for 30 minutes. Only a hash of the token is stored.

### `PUT /api/v1/password-resets/{token}`

```json
{ "password": "new-password" }
```

Response `204`. It revokes every refresh token of the account, so every device signs in again. It answers `400` on `password` under 8 characters, and `410` when the link expired or was already used.

### `GET /api/v1/me/terms`

```json
[{ "year": 2026, "term": 2 }, { "year": 2026, "term": 1 }]
```

### `GET /api/v1/me/terms/{year}/{term}/enrollments`

```json
[
  {
    "subject": "Banco de Dados",
    "classSection": "BAN01",
    "courseLoad": 72,
    "finalGrade": null,
    "absences": 0,
    "attendancePercentage": null,
    "result": "Cursando"
  }
]
```

`finalGrade` and `attendancePercentage` are `null` while SIGA has no value yet, such as a subject in progress.

### `POST /api/v1/me/syncs`

Asks for a sync of one term with `{ "year": 2026, "term": 1 }`, or of every term SIGA has with `{ "scope": "full" }`. It answers `202` with `Location: /api/v1/me/sync` and no body, and `400` when `year` or `term` is missing. A worker runs it within seconds, stores the grades and notifies about any new grade. While the job is paused for a rejected credential, the request is ignored.

### `GET /api/v1/me/sync`

```json
{
  "lastSyncedAt": "2026-11-20T12:00:00Z",
  "nextRunAt": "2026-11-20T13:00:00Z",
  "running": false,
  "pending": false,
  "attempts": 1,
  "lastErrorReason": "SIGA_UNAVAILABLE"
}
```

After `POST /me/syncs`, poll while `pending` or `running` is `true`. Then `lastSyncedAt` moved means success, and otherwise `lastErrorReason` tells why it failed: `INVALID_CREDENTIAL`, `SIGA_UNAVAILABLE`, `SIGA_CHANGED` or `UNKNOWN`. `INVALID_CREDENTIAL` means the job is paused until the credential is updated.

### `PUT /api/v1/me/siga-credential`

```json
{ "cpf": "00000000000", "password": "new-siga-password" }
```

Replaces the stored SIGA credential, resumes a paused job and schedules a sync right away. It answers `204`, `409` with `"field": "cpf"` when another student registered that CPF, and `400` for a blank field.

### `GET /api/v1/me/notifications?page=0&size=20`

Newest first. `size` defaults to 20 and is capped at 100. `kind` is `GRADE_POSTED` for a new grade and `ANNOUNCEMENT` for an admin message.

```json
{
  "content": [{ "id": 7, "message": "Ana, você possui uma nota nova da matéria Banco de Dados", "kind": "GRADE_POSTED", "createdAt": "2026-11-20T12:00:00Z" }],
  "page": { "size": 20, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

### `POST /api/v1/notifications` and `POST /api/v1/users/{id}/notifications`

```json
{ "message": "Grades are out" }
```

`message` is required and capped at 500 characters. Broadcasting answers `202` with an empty body. Notifying one user, by public id, stores the notification and answers `201` with it and its recipient, or `404` when the user does not exist:

```json
{
  "id": 8,
  "message": "Grades are out",
  "kind": "ANNOUNCEMENT",
  "createdAt": "2026-11-20T12:00:00Z",
  "recipient": { "id": "01a1f973-13ad-7a5c-80df-bf421ada5df1", "fullName": "Ana Souza" }
}
```

### `GET /api/v1/users?query=ana&page=0&size=20`

Admins only. Matches part of the email or name, ignoring case, ordered by name. Same page shape as notifications, with users in the shape of `/me`.
