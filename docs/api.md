# API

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

## `POST /api/v1/users`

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

## `POST /api/v1/sessions`

```json
{ "email": "student@example.com", "password": "app-password" }
```

Response `200` (`401` on wrong credentials):

```json
{ "accessToken": "eyJ...", "refreshToken": "q1Vb...", "userId": "01a1f973-13ad-7a5c-80df-bf421ada5df1" }
```

The app registers `userId` as the OneSignal external user id, which is how user notifications and new-grade pushes reach the device.

## `POST /api/v1/sessions/refresh`

```json
{ "refreshToken": "q1Vb..." }
```

Response `200` has the same body as `/sessions`, with a new refresh token. The one sent is spent: using it again revokes the whole session, so a stolen token works at most until its owner refreshes. It answers `401` for an unknown, expired, reused or revoked token.

## `POST /api/v1/sessions/revoke`

Logs out. Same body as `/sessions/refresh`. It answers `204` and revokes every refresh token of that session.

## `POST /api/v1/password-resets`

```json
{ "email": "ana@edu.udesc.br" }
```

Response `202`, whether or not the email is registered, so the answer never tells who has an account. A registered address gets an email with a single-use link to `{PUBLIC_URL}/reset-password?token=...`, valid for 30 minutes. Only a hash of the token is stored.

## `PUT /api/v1/password-resets/{token}`

```json
{ "password": "new-password" }
```

Response `204`. It revokes every refresh token of the account, so every device signs in again. It answers `400` on `password` under 8 characters, and `410` when the link expired or was already used.

## `GET /api/v1/me/terms`

```json
[{ "year": 2026, "term": 2 }, { "year": 2026, "term": 1 }]
```

## `GET /api/v1/me/terms/{year}/{term}/enrollments`

```json
[
  {
    "subject": "Banco de Dados",
    "classSection": "BAN01",
    "courseLoad": 72,
    "finalGrade": null,
    "absences": 0,
    "attendancePercentage": null,
    "result": "Cursando",
    "partialAverage": 7.5,
    "assessments": [
      { "code": "P1", "name": "Prova 1", "date": "2026-05-05", "grade": 7.5, "classAverage": 6.8 },
      { "code": "P2", "name": "Prova 2", "date": "2026-06-20", "grade": null, "classAverage": null }
    ]
  }
]
```

`finalGrade` and `attendancePercentage` are `null` while SIGA has no value yet, such as a subject in progress. `assessments` lists the partial grades SIGA shows for the subject, and `partialAverage` is SIGA's average of them. An assessment's `grade` and `classAverage` are `null` until it is graded.

## `POST /api/v1/me/syncs`

Asks for a sync of one term with `{ "year": 2026, "term": 1 }`, or of every term SIGA has with `{ "scope": "full" }`. It answers `202` with `Location: /api/v1/me/sync` and no body, and `400` when `year` or `term` is missing. A worker runs it within seconds, stores the grades and notifies about any new grade. While the job is paused for a rejected credential, the request is ignored.

## `GET /api/v1/me/sync`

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

## `PUT /api/v1/me/siga-credential`

```json
{ "cpf": "00000000000", "password": "new-siga-password" }
```

Replaces the stored SIGA credential, resumes a paused job and schedules a sync right away. It answers `204`, `409` with `"field": "cpf"` when another student registered that CPF, and `400` for a blank field.

## `GET /api/v1/me/notifications?page=0&size=20`

Newest first. `size` defaults to 20 and is capped at 100. `kind` is `GRADE_POSTED` for a new grade and `ANNOUNCEMENT` for an admin message.

```json
{
  "content": [{ "id": 7, "message": "Ana, você possui uma nota nova da matéria Banco de Dados", "kind": "GRADE_POSTED", "createdAt": "2026-11-20T12:00:00Z" }],
  "page": { "size": 20, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

## `POST /api/v1/notifications` and `POST /api/v1/users/{id}/notifications`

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

## `GET /api/v1/users?query=ana&page=0&size=20`

Admins only. Matches part of the email or name, ignoring case, ordered by name. Same page shape as notifications, with users in the shape of `/me`.
