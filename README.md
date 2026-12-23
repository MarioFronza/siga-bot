# siga-bot

siga-bot logs into [SIGA](https://siga.udesc.br), UDESC's academic system, on behalf of a student, so they don't have to keep checking it. It keeps the semester grades and the partial grade of every assessment, and sends a push notification as soon as a new grade shows up. It is for UDESC students who want their grades in one place, and for anyone curious about a small Kotlin Multiplatform project with a real server behind it.

Use the web app at [siga.mariofronza.dev](https://siga.mariofronza.dev), or get the Android APK and the desktop installers from the [latest release](https://github.com/MarioFronza/siga-bot/releases/latest).

## Screenshots

| Sign in | Grades | Subject | Notifications | Dark theme |
| --- | --- | --- | --- | --- |
| <img src="docs/screenshots/sign-in.png" width="160" alt="Sign in"> | <img src="docs/screenshots/grades.png" width="160" alt="Grades of the term"> | <img src="docs/screenshots/subject-detail.png" width="160" alt="Subject with its assessments"> | <img src="docs/screenshots/notifications.png" width="160" alt="Notifications"> | <img src="docs/screenshots/dark.png" width="160" alt="Grades in the dark theme"> |

<img src="docs/screenshots/desktop.png" alt="Desktop layout with the subject list and the open subject side by side">

All data in the screenshots is fake.

## How it works

```mermaid
flowchart LR
    apps["Student apps (Android, iOS, desktop, web)"]
    subgraph server["siga-bot server"]
        api["REST API"]
        sync["Sync job (every student, every hour)"]
        push["Push sender"]
    end
    db[("Postgres")]
    siga["UDESC SIGA"]
    onesignal["OneSignal"]
    phone["Android phone"]

    apps -->|"sign in, read grades"| api
    api --> db
    sync -->|"logs in as the student"| siga
    siga -->|"semester results and partial grades"| sync
    sync -->|"saves grades, queues a push per new grade"| db
    db -->|"queued pushes"| push
    push --> onesignal
    onesignal -->|"new grade notification"| phone
```

The student signs up with their SIGA CPF and password, which the server stores encrypted. A background job logs into SIGA for every student once an hour, reads the results and the partial grades of each subject, and stores what changed. A new grade becomes a notification in the app and a push to the Android app through OneSignal. Desktop, web and iOS do not receive pushes yet.

## Features

- Grades of every term, with absences, attendance and course load per subject
- Partial grades per assessment, with the class average and SIGA's partial average
- Push notification on Android when a final grade or an assessment grade appears
- Notification history, plus admin announcements to everyone or to one student
- Sync on demand, with the status of the last run
- Sign up, sign in, password reset by email, SIGA credential update and account deletion
- One Compose Multiplatform app for Android, iOS, desktop and web, in light and dark themes, with a list and detail layout on wide screens

## Install

Each release attaches the apps to its [GitHub release](https://github.com/MarioFronza/siga-bot/releases/latest), all pointed at `https://siga.mariofronza.dev`:

- Android: download `siga-bot-vX.Y.Z.apk` on the phone and open it. Android asks once to allow installs from that source.
- Linux: `sudo apt install ./siga-bot_X.Y.Z_amd64.deb`.
- macOS: open `siga-bot-X.Y.Z.dmg` and drag the app to Applications. The package is not notarized, so the first launch needs right click, Open.
- Windows: run `siga-bot-X.Y.Z.msi`.

## Run it locally

You need Java 25 and Docker. Building the server runs the database migrations against a throwaway Postgres container to generate the jOOQ classes, so Docker must be running.

### Configuration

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

### Server

With Docker Compose, after building the distribution the image packages:

```bash
./gradlew :server:infrastructure:distTar
docker compose up --build
```

The API and the web app listen on `http://localhost:8080`.

Without the app container (needs a running Postgres):

```bash
export $(grep -v '^#' .env | xargs)
export DATASOURCE_URL=jdbc:postgresql://localhost:5432/sigabot
./gradlew :server:infrastructure:installDist
server/infrastructure/build/install/siga-bot/bin/siga-bot
```

### Apps

The Android app needs the Android SDK (compileSdk 37.1), and the iOS app needs a Mac with Xcode.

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

## Project structure

```
server/domain           entities, value objects and gateway interfaces
server/application      one folder per use case
server/infrastructure   Postgres, SIGA scraper, OneSignal, HTTP API, workers
shared/api              request and response models shared by server and apps
app/shared              screens and ViewModels for every platform
app/androidApp, iosApp, desktopApp, webApp   platform entry points
```

More in [docs/architecture.md](docs/architecture.md) (layers, apps, grade sync, database), [docs/api.md](docs/api.md) (endpoints) and [docs/deployment.md](docs/deployment.md) (CI, releases, running the published image).

## Contributing

Issues and pull requests are welcome. Pull request titles follow [Conventional Commits](https://www.conventionalcommits.org), because the squash commit drives [release-please](https://github.com/googleapis/release-please), which bumps the version and writes `CHANGELOG.md`. Run the build and the tests before opening one:

```bash
./gradlew build
```

The integration and end-to-end tests need Docker. See [docs/architecture.md](docs/architecture.md#tests) for a faster unit-only run.

## License

[MIT](LICENSE)
