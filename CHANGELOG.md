# Changelog

## [3.9.3](https://github.com/MarioFronza/siga-bot/compare/v3.9.2...v3.9.3) (2026-12-29)


### Bug Fixes

* **app:** keep skiko calls out of tail position for safari 27.2 ([#235](https://github.com/MarioFronza/siga-bot/issues/235)) ([99124ec](https://github.com/MarioFronza/siga-bot/commit/99124ece792a11f02b01477307976c667a6879e4))

## [3.9.2](https://github.com/MarioFronza/siga-bot/compare/v3.9.1...v3.9.2) (2026-12-24)


### Bug Fixes

* **app:** show each toast once from a single host that outlives navigation ([#233](https://github.com/MarioFronza/siga-bot/issues/233)) ([b663055](https://github.com/MarioFronza/siga-bot/commit/b663055cfe9d769a42490b6fb25fcadfc7ebae20))

## [3.9.1](https://github.com/MarioFronza/siga-bot/compare/v3.9.0...v3.9.1) (2026-12-24)


### Bug Fixes

* read every assessment grade and refresh the grades after a sync ([#231](https://github.com/MarioFronza/siga-bot/issues/231)) ([4948144](https://github.com/MarioFronza/siga-bot/commit/4948144b37bb538d377f714c5f1697574a7eb593))

## [3.9.0](https://github.com/MarioFronza/siga-bot/compare/v3.8.0...v3.9.0) (2026-12-24)


### Features

* **app:** lay out web and desktop for wide windows ([#230](https://github.com/MarioFronza/siga-bot/issues/230)) ([59a13dc](https://github.com/MarioFronza/siga-bot/commit/59a13dc68e73c90297aa937f64bf638c4891e00b))
* show the grade of every assessment of each subject ([#227](https://github.com/MarioFronza/siga-bot/issues/227)) ([45719ba](https://github.com/MarioFronza/siga-bot/commit/45719ba2c7bf25c05832762b8e71f37614018729))


### Bug Fixes

* **app:** cache the web app modules and show a loading screen ([#228](https://github.com/MarioFronza/siga-bot/issues/228)) ([c927e2e](https://github.com/MarioFronza/siga-bot/commit/c927e2e4f6afcb22085d3f17294e4f05f8c85f31))

## [3.8.0](https://github.com/MarioFronza/siga-bot/compare/v3.7.0...v3.8.0) (2026-12-23)


### Features

* **app:** adapt layouts to material window size classes ([#224](https://github.com/MarioFronza/siga-bot/issues/224)) ([226909b](https://github.com/MarioFronza/siga-bot/commit/226909b22181c0014e9d909bdf72548d257e5770))

## [3.7.0](https://github.com/MarioFronza/siga-bot/compare/v3.6.0...v3.7.0) (2026-12-22)


### Features

* **app:** forgot password and new password screens ([#222](https://github.com/MarioFronza/siga-bot/issues/222)) ([3b51d78](https://github.com/MarioFronza/siga-bot/commit/3b51d78fa331f05c00b8ed0497e1d21347234b80))
* **server:** password reset by email ([#221](https://github.com/MarioFronza/siga-bot/issues/221)) ([54be3f3](https://github.com/MarioFronza/siga-bot/commit/54be3f3998bb8e0bb3cd3dfff1877f94e91f67b9))

## [3.6.0](https://github.com/MarioFronza/siga-bot/compare/v3.5.0...v3.6.0) (2026-12-22)


### Features

* **app:** side bar and card grid on wide windows ([#219](https://github.com/MarioFronza/siga-bot/issues/219)) ([81dc344](https://github.com/MarioFronza/siga-bot/commit/81dc3446c10ac6f3a3ef828247a19f5d108d07a7))

## [3.5.0](https://github.com/MarioFronza/siga-bot/compare/v3.4.2...v3.5.0) (2026-12-22)


### Features

* **app:** agis design system and student screens ([668b4b3](https://github.com/MarioFronza/siga-bot/commit/668b4b3a7c7aaf158065206f8361cf1ab9995d1e))


### Bug Fixes

* **deps:** bump flyway from 12.11.0 to 13.15.0 ([#179](https://github.com/MarioFronza/siga-bot/issues/179)) ([6064d3a](https://github.com/MarioFronza/siga-bot/commit/6064d3ab19e9a7c8db05ba8eed1f8f557e804601))
* **deps:** bump the gradle group across 1 directory with 34 updates ([#218](https://github.com/MarioFronza/siga-bot/issues/218)) ([cfc602e](https://github.com/MarioFronza/siga-bot/commit/cfc602e81f1cb4d3fe9bc4d3108aec08a87bb07c))
* **docker:** remove the pebble binary from the image ([#180](https://github.com/MarioFronza/siga-bot/issues/180)) ([b9b3aa6](https://github.com/MarioFronza/siga-bot/commit/b9b3aa6c92d5640fb71e165ccb19786d412afa96))

## [3.4.2](https://github.com/MarioFronza/siga-bot/compare/v3.4.1...v3.4.2) (2026-12-12)


### Code Refactoring

* **infrastructure:** replace the HTTP engine and HTML parser with Kotlin libraries ([#175](https://github.com/MarioFronza/siga-bot/issues/175)) ([579fbcb](https://github.com/MarioFronza/siga-bot/commit/579fbcbf8d2cefed69dd0a91ea5173234edbb445))
* **infrastructure:** sign access tokens with kotlinx serialization ([#174](https://github.com/MarioFronza/siga-bot/issues/174)) ([cc707d2](https://github.com/MarioFronza/siga-bot/commit/cc707d25629b554a82e3f22fb0be6c7fdc2fa742))

## [3.4.1](https://github.com/MarioFronza/siga-bot/compare/v3.4.0...v3.4.1) (2026-12-12)


### Bug Fixes

* **deps:** bump the gradle group across 1 directory with 8 updates ([#172](https://github.com/MarioFronza/siga-bot/issues/172)) ([423d738](https://github.com/MarioFronza/siga-bot/commit/423d7388f045bd3514aa305cf559bab61b524b85))

## [3.4.0](https://github.com/MarioFronza/siga-bot/compare/v3.3.1...v3.4.0) (2026-12-05)


### Features

* **api:** add a multiplatform API contract module ([#131](https://github.com/MarioFronza/siga-bot/issues/131)) ([b56856c](https://github.com/MarioFronza/siga-bot/commit/b56856cc6509f04d3a7a99abc82e1127de336653))
* **app:** list notifications ([#141](https://github.com/MarioFronza/siga-bot/issues/141)) ([bd1a64e](https://github.com/MarioFronza/siga-bot/commit/bd1a64e04ae6ddadcdc3dd6f7f2f9614391ee63a))
* **app:** scaffold the compose multiplatform app ([#136](https://github.com/MarioFronza/siga-bot/issues/136)) ([eed7295](https://github.com/MarioFronza/siga-bot/commit/eed729544fafb4521d9976aa7c33498f1dc190b0))
* **app:** send android pushes through onesignal ([#142](https://github.com/MarioFronza/siga-bot/issues/142)) ([19e7a23](https://github.com/MarioFronza/siga-bot/commit/19e7a232715aa4e57299a7f7141941fa055c7f6a))
* **app:** show grades per term and trigger syncs ([#140](https://github.com/MarioFronza/siga-bot/issues/140)) ([c072721](https://github.com/MarioFronza/siga-bot/commit/c072721384e13c7e5a94b04663962ada3098c2b1)), closes [#120](https://github.com/MarioFronza/siga-bot/issues/120)
* **app:** sign up, sign in and keep the session ([#137](https://github.com/MarioFronza/siga-bot/issues/137)) ([6652b28](https://github.com/MarioFronza/siga-bot/commit/6652b28adecc9f98ed865f58dcf2e47133e2758d)), closes [#119](https://github.com/MarioFronza/siga-bot/issues/119)
* **app:** update the SIGA credential when SIGA rejects it ([#143](https://github.com/MarioFronza/siga-bot/issues/143)) ([60d5c97](https://github.com/MarioFronza/siga-bot/commit/60d5c9745d0fd9b817e38246065e45b18679223a)), closes [#122](https://github.com/MarioFronza/siga-bot/issues/122)
* serve the web app from the server ([#138](https://github.com/MarioFronza/siga-bot/issues/138)) ([18923d0](https://github.com/MarioFronza/siga-bot/commit/18923d0354b2037e639521a42b3dd967386d8bc0))

## [3.3.1](https://github.com/MarioFronza/siga-bot/compare/v3.3.0...v3.3.1) (2026-12-05)


### Bug Fixes

* **deps:** bump com.squareup.okhttp3:mockwebserver from 4.12.0 to 5.5.1 ([#107](https://github.com/MarioFronza/siga-bot/issues/107)) ([d2231b5](https://github.com/MarioFronza/siga-bot/commit/d2231b5a2e025140f3cf7f0aa2f73fa9fcfd73b2))
* **deps:** bump the gradle group with 5 updates ([#106](https://github.com/MarioFronza/siga-bot/issues/106)) ([fecaa2f](https://github.com/MarioFronza/siga-bot/commit/fecaa2fbae01a17a76e81dc05cf88aa8b097d5a1))

## [3.3.0](https://github.com/MarioFronza/siga-bot/compare/v3.2.0...v3.3.0) (2026-11-21)


### Features

* detect a login SIGA rejects ([#103](https://github.com/MarioFronza/siga-bot/issues/103)) ([19fbe0e](https://github.com/MarioFronza/siga-bot/commit/19fbe0ee7293ac35bfced27f112660669f232931))
* pause syncing when SIGA rejects the credential ([#99](https://github.com/MarioFronza/siga-bot/issues/99)) ([27d2890](https://github.com/MarioFronza/siga-bot/commit/27d28906c31378ab5c53d8bbd26f0f491afd500a))
* rate limit the routes that trigger SIGA logins ([#100](https://github.com/MarioFronza/siga-bot/issues/100)) ([251a433](https://github.com/MarioFronza/siga-bot/commit/251a4332d7adf4d784d40385bff28b91e2119b6a))
* tell why a sync failed instead of exposing the raw error ([#98](https://github.com/MarioFronza/siga-bot/issues/98)) ([5c246bc](https://github.com/MarioFronza/siga-bot/commit/5c246bce88a7d90a30012b0144f9ed6a3a9eef67))

## [3.2.0](https://github.com/MarioFronza/siga-bot/compare/v3.1.1...v3.2.0) (2026-11-21)


### Features

* expose the student's sync status ([#87](https://github.com/MarioFronza/siga-bot/issues/87)) ([4629b1a](https://github.com/MarioFronza/siga-bot/commit/4629b1ad7d905520c6260e6503355bf3c0cc0147))
* expose the user's roles on /me ([#81](https://github.com/MarioFronza/siga-bot/issues/81)) ([2abc89a](https://github.com/MarioFronza/siga-bot/commit/2abc89ae9211233dad668c0f4d53f17f28708463))
* let admins search students ([#89](https://github.com/MarioFronza/siga-bot/issues/89)) ([473f78a](https://github.com/MarioFronza/siga-bot/commit/473f78a2d4e2e6d6dc8873755294e04021e50f31))
* let students update their SIGA credential ([#90](https://github.com/MarioFronza/siga-bot/issues/90)) ([945f7da](https://github.com/MarioFronza/siga-bot/commit/945f7dabfb305570adc85bb7980f2162c4dc3e4c))
* list the invalid fields of a bad request ([#83](https://github.com/MarioFronza/siga-bot/issues/83)) ([b195567](https://github.com/MarioFronza/siga-bot/commit/b195567ace123c0fac85a414b824a3bfc466466c))
* return the recipient of a direct notification ([#91](https://github.com/MarioFronza/siga-bot/issues/91)) ([d01f90c](https://github.com/MarioFronza/siga-bot/commit/d01f90c1099ac6fcc6292f0fd1134a8de3576518))
* run requested syncs in the background ([#88](https://github.com/MarioFronza/siga-bot/issues/88)) ([b0dd465](https://github.com/MarioFronza/siga-bot/commit/b0dd465a4625fe20da111a8909f3d98e1d9ed3b0))
* tell grade notifications from announcements ([#86](https://github.com/MarioFronza/siga-bot/issues/86)) ([df9ae96](https://github.com/MarioFronza/siga-bot/commit/df9ae96265b7fac44e7d045e3c4bb3cb97d87bb6))
* tell rate-limited clients when to retry ([#84](https://github.com/MarioFronza/siga-bot/issues/84)) ([c9456de](https://github.com/MarioFronza/siga-bot/commit/c9456deb897f65f5a6bce6533a4976ada6699a1d))
* tell which field a sign-up conflict is about ([#82](https://github.com/MarioFronza/siga-bot/issues/82)) ([05fe803](https://github.com/MarioFronza/siga-bot/commit/05fe803fda87fe749854ed2cbe16208bfbf0ec25))


### Bug Fixes

* cap notification messages at 500 characters ([#85](https://github.com/MarioFronza/siga-bot/issues/85)) ([05bbac4](https://github.com/MarioFronza/siga-bot/commit/05bbac4d61da5c443044fba779b888937f971577))
* keep grades empty while a subject is in progress ([#80](https://github.com/MarioFronza/siga-bot/issues/80)) ([d2ba894](https://github.com/MarioFronza/siga-bot/commit/d2ba894150901cb9aee17c30917d4471cc947b96))

## [3.1.1](https://github.com/MarioFronza/siga-bot/compare/v3.1.0...v3.1.1) (2026-11-21)


### Bug Fixes

* treat a push OneSignal rejects as failed ([#60](https://github.com/MarioFronza/siga-bot/issues/60)) ([e3c4245](https://github.com/MarioFronza/siga-bot/commit/e3c42451acf10585f0fd85d9357dc80f3d77b49b))


### Performance Improvements

* bound SIGA and OneSignal calls with timeouts ([#65](https://github.com/MarioFronza/siga-bot/issues/65)) ([3649b19](https://github.com/MarioFronza/siga-bot/commit/3649b19dfacd8999971d6dc31fd368be28bd872a))
* keep every sync slot busy instead of waiting for the slowest of a batch ([#63](https://github.com/MarioFronza/siga-bot/issues/63)) ([c669fbf](https://github.com/MarioFronza/siga-bot/commit/c669fbf481e702b99eda4fc48e47b2c8e691f35e))
* run scheduled jobs and requests on virtual threads and size the JVM heap ([#61](https://github.com/MarioFronza/siga-bot/issues/61)) ([ae23e69](https://github.com/MarioFronza/siga-bot/commit/ae23e69603f62b75ea0bffc42063f959be4d8365))
* write nothing when a sync finds nothing new ([#64](https://github.com/MarioFronza/siga-bot/issues/64)) ([10c7a7e](https://github.com/MarioFronza/siga-bot/commit/10c7a7e75937e614ae7e9d3353d0846ee3e359af))

## [3.1.0](https://github.com/MarioFronza/siga-bot/compare/v3.0.0...v3.1.0) (2026-11-20)


### Features

* rotate and revoke refresh tokens, rate limit auth and bootstrap admins ([#53](https://github.com/MarioFronza/siga-bot/issues/53)) ([224a7a0](https://github.com/MarioFronza/siga-bot/commit/224a7a05629523664c85f171a6432f81bbef0618))
* scale the grade sync with a job queue and an outbox ([#52](https://github.com/MarioFronza/siga-bot/issues/52)) ([21a6754](https://github.com/MarioFronza/siga-bot/commit/21a6754bd0670028dbe9baea31047f21f8e3b692))
* sync the latest period SIGA lists instead of a configured one ([#51](https://github.com/MarioFronza/siga-bot/issues/51)) ([8d3b2d6](https://github.com/MarioFronza/siga-bot/commit/8d3b2d6f83c22d54d9900785128fd76253774c43))

## [3.0.0](https://github.com/MarioFronza/siga-bot/compare/v2.0.1...v3.0.0) (2026-11-20)


### ⚠ BREAKING CHANGES

* every route except /health moved under /api/v1, the refresh token now goes in the request body, and several JSON fields were renamed. The app has to move to the new contract.

### Features

* serve the api under /api/v1 with resource-oriented routes ([#33](https://github.com/MarioFronza/siga-bot/issues/33)) ([d55bf18](https://github.com/MarioFronza/siga-bot/commit/d55bf18a102eb3429b1c6cb0c69821c76027f644))

## [2.0.1](https://github.com/MarioFronza/siga-bot/compare/v2.0.0...v2.0.1) (2026-11-20)


### Bug Fixes

* keep the hourly retrieve going when one student fails ([#29](https://github.com/MarioFronza/siga-bot/issues/29)) ([ba0b9ff](https://github.com/MarioFronza/siga-bot/commit/ba0b9ff5ee747f0584545df63ecc51a7aef62914))

## [2.0.0](https://github.com/MarioFronza/siga-bot/compare/v1.0.1...v2.0.0) (2026-11-20)


### ⚠ BREAKING CHANGES

* the database must be recreated, because Flyway refuses to start on a schema it did not create. API responses no longer include internal period ids, year is an integer, and notifications drop entityId.

### Features

* manage the schema with flyway and redesign the data model ([#26](https://github.com/MarioFronza/siga-bot/issues/26)) ([1f97e22](https://github.com/MarioFronza/siga-bot/commit/1f97e223db07568b6879ce48b8035070c5ce02c6))

## [1.0.1](https://github.com/MarioFronza/siga-bot/compare/v1.0.0...v1.0.1) (2026-11-20)


### Bug Fixes

* **deps:** bump the gradle group with 2 updates ([#16](https://github.com/MarioFronza/siga-bot/issues/16)) ([275b3c7](https://github.com/MarioFronza/siga-bot/commit/275b3c7c5215c7be360df67012deaef511994ddd))

## 1.0.0 (2026-11-20)


### Features

* add container healthcheck on /health ([e1a002c](https://github.com/MarioFronza/siga-bot/commit/e1a002cd28e4fc6c5012f210b891ab0e7b55aedd))
* fail fast naming missing environment variables ([997c072](https://github.com/MarioFronza/siga-bot/commit/997c072c876536aad8d7e45b6770843bef9d7443))
