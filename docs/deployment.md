# Deployment

How changes ship: CI checks, releases, app packages and running the published image.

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

The image needs the [environment variables](../README.md#configuration) plus `DATASOURCE_URL` pointing at Postgres. It listens on `8080` and reports readiness through `/health/ready`, which also checks the database, so `docker ps` shows `healthy` once it can serve.

```bash
docker run -d --name siga-bot --restart unless-stopped --env-file .env \
  -e DATASOURCE_URL=jdbc:postgresql://<db-host>:5432/sigabot \
  -p 8080:8080 mariofronza/siga-bot:latest
```

[Watchtower](https://containrrr.dev/watchtower/) on the same host picks up each new `latest` and restarts the container, so merging a release pull request is the whole deploy.

If a variable is missing, the container stops with `Missing required environment variables: ...`.

To expose it over HTTPS, point a Cloudflare Tunnel route at `http://<host>:8080`.
