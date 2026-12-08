# CLAUDE.md

Guidance for working in this repository.

## What this is

`com.intechcore.polarion.extension.admin-menu-organizer` - a Polarion ALM extension that sorts the
sections of the Administration menu alphabetically. It builds on the SBB
`ch.sbb.polarion.extension.generic` framework (parent POM) and targets
**Polarion 2606 / Tomcat 11 / Jakarta EE 11**.

Polarion 2612 keeps the administration menu entries in declaration order. Polarion 2606 shuffled them
at every restart, and earlier versions of this extension offered an "entries in declaration order"
mode against that. This branch keeps only "folders alphabetically". The extension reorders what
Polarion already loaded. It adds no entries and removes none.

## Build & verify

```bash
mvn clean package            # do NOT pass -s .mvn/settings.xml locally, it is for CI only
mvn clean install -P local-install-into-polarion   # deploy into $POLARION_HOME
```

- The React UI build is **inherited from the generic parent** (its `ui-build-react-app` profile,
  activated by the presence of `ui/package.json`): it installs Node, runs `npm ci` + `npm run build`
  in `ui/`, and copies `ui/dist` into `src/main/resources/webapp/admin-menu-organizer-app/`. This pom
  carries no UI build of its own - do not add one back.
- **Tests** run on `mvn test`/`package`: Java via surefire (JUnit 5 + AssertJ + Mockito, inherited
  from the parent) and the frontend suite through the parent's test-phase execution.
  `-Dui.tests.skip=true` skips only the JS tests. Frontend tests live in `ui/test/**` and run in
  **Vitest browser mode** (a real Chromium via Playwright), with an istanbul **90%** gate on all four
  metrics. There are no Playwright e2e tests in this suite: the only browser tests driven by
  Playwright directly are the manual system tests in `ui/systest`, which CI never runs.
- **Visual regression**: `ui/test/*.visual.test.tsx` capture `ui/test/expected/**`. They are
  pixel-locked to the pinned Playwright Docker image and skip themselves anywhere else
  (`__PIXEL_REFERENCES__`). Regenerate only with `npm run test:update:docker`, never by hand.
- **After a failed `local-install-into-polarion`, check the jar landed.** A failure empties this
  extension's own plugins directory, and Polarion then starts without the extension.

UI dev loop (hot reload against a running Polarion):

```bash
cd ui
cp .env.local.template .env.local   # set VITE_BASE_URL and (optional) VITE_BEARER_TOKEN
npm run dev                          # http://localhost:5173/?feature=menu-order (or ?feature=about)
npx tsc --noEmit                     # type-check (vite build does NOT type-check)
```

## System tests

They run against a **running Polarion** and are **never part of CI**. Two suites, both manual:

```bash
# The REST side: the setting is stored where it belongs and refused where it does not.
# The credentials are POLARION_USER and POLARION_PASSWORD, admin/admin by default. No token:
# every call goes to /internal, which takes a session.
mvn -Psystem-tests test

# The menu the server draws, in the browser. The first needs no reference image.
cd ui && npm run systest                 # the order, on this machine
npm run systest:docker                   # the same, plus the screenshot, in the pinned image
npm run systest:update:docker            # rewrites ui/systest/expected/
```

- `src/test/java/.../system/*SystemTest.java` is excluded by surefire by default; the `system-tests`
  profile includes only those. Without a Polarion answering, every one of them **skips**.
- `ui/systest/` drives a browser: it signs in, opens Administration, reads the entries the page
  draws and asserts the order with the mode on and off. That is the only place the product's promise can be
  checked end to end, because the menu is drawn by GWT and no endpoint reports it. Whether a save
  reached the live menu is therefore asserted there, not from the log: this repository does not
  assert log output.
- The section order with the mode off is **read as a baseline**, not predicted: it depends on the
  extensions installed. The suite compares what it gets back after switching the mode off with that
  baseline.
- **Polarion answers only requests whose Host header matches `base.url`** (`http://localhost`), and a
  browser writes that header from the URL it opens. Inside the container the suite therefore reaches
  Polarion through `systest/host-bridge.mjs`, a TCP forward from `localhost` on the port
  `POLARION_URL` names: 80 by default, 443 under https.
- **Both suites write one global setting**, the `Default` menu order, and each puts back what it
  found. Run one suite at a time against an instance: overlapping runs restore each other's
  temporary mode. The Java client uses the trust store of its JVM, so an https instance with a
  certificate that JVM does not trust fails the run rather than skipping it.
- The settings endpoints of generic need a **session**: under a token they answer 409, "Cannot find
  request attributes in the request context". Both suites sign in with the login form, which carries
  a CSRF token in a hidden field.
- The suites change the stored menu order and put back what they found. A server that stored no
  setting gets it removed again: the revisions endpoint is what tells "nothing stored" from "the
  mode off", because the content endpoint answers the defaults for both. **What they cannot put
  back is the revision history**: every save writes a revision of the global `Default` setting, and those
  stay. A run leaves about ten of them. Run the suites against a development instance, not against a
  server whose settings history anyone reads.

## CI

GitHub Actions runs four workflows:

- `ci.yml`, on every pull request and on `main`:
  - `lint`: actionlint and zizmor audit the workflows.
  - `build`: `mvn -s .mvn/settings.xml clean verify` with the Java and UI tests and the Polarion
    compatibility check, then the SonarCloud analysis. It fails when the build changes
    `docs/openapi.json`. The analysis is skipped while `SONAR_TOKEN` is missing.
  - `pre-commit`: all hooks, except `no-commit-to-branch`, the git identity check and the Docker UI
    tests.
  - `conventional-commits`: commitizen checks the pull request title and its commits.
- `scorecard.yml`: OpenSSF Scorecard, weekly and on `main`. Findings go to code scanning.
- `bump-version.yml`: dispatched by hand with `patch`, `minor` or `major`, on `main` or on a
  `release-v<major>` branch, and releases that branch. A release branch refuses `major`. It sets the release
  version in the pom, cuts the `## [Unreleased]` section of `CHANGELOG.md` into the release, commits
  it, tags it `v<version>` and pushes to that branch. It pushes with `PAT_TOKEN` through `GIT_ASKPASS`
  on purpose: a tag pushed with the default `GITHUB_TOKEN` starts no further workflow, so
  `release.yml` would never see it.
- `release.yml`: runs on a `v*` tag. It refuses a release that exists already, reads the notes from
  `CHANGELOG.md`, then runs `deploy` with the profiles `release-sign-artifacts-with-gpg` (from generic) and `central-publishing` (from `pom.xml`): the
  tests run and the signed bundle goes to Maven Central. It attests the jars and the pom, and creates
  the GitHub release with `gh release create` in one call. Releases are immutable. A second job
  returns the branch of the tag to the next `-SNAPSHOT`. Only a release of `main` becomes the
  latest GitHub release. The Central credentials and the GPG key are the org
  secrets `SONATYPE_USERNAME`, `SONATYPE_TOKEN`, `GPG_PRIVATE_KEY` and `GPG_PASSPHRASE`, granted to
  this repository by name. `.mvn/settings.xml` maps them to the server `sonatype-central`.
- The `central-publishing` profile publishes a flattened pom (flatten-maven-plugin, mode `ossrh`).
  Central refuses a pom whose parent it cannot resolve, and generic 17 lives in JFrog only. The
  profile returns once Central has validated the bundle (`waitUntil=validated`), so a slow
  publication does not time out the release job.

pre-commit and commitizen are installed from `.github/requirements/*.txt`, pinned by hash. After a
version change in the `.in` file, recompile with `uv pip compile --generate-hashes --universal
--python-version=3.14 <in> --output-file=<txt>`. Renovate does that itself.

The Polarion artifacts come from the Intechcore Nexus through the repository secrets `NEXUS_URL`,
`NEXUS_USERNAME` and `NEXUS_PASSWORD`. `.mvn/settings.xml` declares Central first, so Nexus only
serves the Polarion artifacts. **Do not reintroduce a groupId remote-repository filter** (`.mvn/rrf`):
the Maven 3.9 resolver matches a groupId exactly, without sub-groups, and it rejected
`com.polarion.alm.projects`. The Maven cache leaves `com/polarion` and `com/siemens` out, because
pull requests from forks can restore the caches of `main`.

**Release branches.** `main` builds against the current Polarion version. `release-v<major>`
carries the last major for the previous one: `release-v0` is Polarion 2606, cut from the commit
before `feat!: build against Polarion 2612`. A fix for both goes to `main` first, then as a
cherry-pick in a pull request to the release branch. The ruleset "Protect release branches"
guards `release-v*` as the default branch is guarded. CI runs on pull requests to either.

## Architecture

Two layers: a Java/Polarion backend and a React frontend.

**Java** (`src/main/java/.../admin_menu_organizer/`)

- `menu/MenuOrderRestorer` - the whole trick. It reads the menu configuration from the HiveMind
  registry, which holds it in declaration order, and writes the planned order back through
  `AdministrationPageExtenderProvider.setAdministrationPageExtenders(Set)`. Both members are public,
  so **the class holds no reflection**: a signature that changes in a future Polarion breaks the
  build instead of a customer's menu. The setter keeps the iteration order of the set it receives,
  which `MenuOrderRestorerTest` pins against the real Polarion class. Everything it touches is
  guarded: an unexpected shape is logged **once** as a warning and the menu is left as Polarion
  built it. No lock is taken, the write is a single reference assignment.
- **Public modifier, not published API.** None of `AdministrationPageExtender(Provider)`,
  `IHiveMindPlatform`, `GuicePlatform` or the HiveMind `Registry` appears in the two javadoc sets
  Polarion publishes as its API (`$POLARION_HOME/polarion/SDK/doc/javadoc` for the Open Java API and
  `doc/javadoc-rendering` for the Rendering API, the same pages as on
  https://testdrive.polarion.com/polarion/sdk/). The administration menu has no documented extension
  point at all, so this extension cannot be written against the Open API. What it does use from
  there: `IPlatform`, `PlatformContext`, `ISecurityService` and `Logger`.
- `menu/MenuOrderModes` - the `foldersAlphabetically` flag as a record, passed to the restorer and
  the planner.
  `MenuOrderSettingsModel.modes()` is the single place that builds it.
- `menu/MenuOrderPlanner` - the pure part: given the extenders in declared order and the flag, it
  computes the order. Without the flag that is the declared order, which is Polarion's own. Sections sort through a `Collator` with `SECONDARY` strength, so the order does not depend
  on the platform locale. This is where most of the unit tests live.
- `MenuOrderStartupListener` - applies the stored order once per server start. It is declared as a
  `<listener>` in `webapp/admin-menu-organizer-app/WEB-INF/web.xml`, not driven from the servlet.
- `settings/MenuOrderSettings` + `MenuOrderSettingsModel` - the persisted settings. The order lives
  in the **global scope under the `Default` name only**; storing it under another name is rejected.
  `delete` re-applies whatever remains, so removing the setting cannot leave a stale menu.
  **A save that does not reach the menu is reported**: `MenuOrderRestorer.apply` answers whether the
  menu now holds the requested order, and the settings turn a `false` into an `IllegalStateException`,
  which generic maps to HTTP 409 with the message the Menu Order page shows. The stored value is
  kept, because that is what the next server start applies.
- `rest/AdminMenuOrganizerRestApplication` - registers the settings with generic's
  `NamedSettingsRegistry`. The extension adds no REST controller of its own: the `/api` and
  `/internal` endpoints all come from generic.
- `AdminMenuOrganizerAppServlet` - a `GenericUiServlet` subclass serving the
  `admin-menu-organizer-app` webapp context.

**React** (`ui/`) - Vite + React 19 + TypeScript SPA on the shared
`@sbb-polarion/react-sbb-polarion` (RSP) library. One app, page selected by `?feature=`:

- `pages/MenuOrder.tsx` - the product surface: the ordering mode, the shared
  `ConfigurationButtons` and the revisions table. It loads only the stored content on mount; the
  revisions and the defaults are fetched when the user asks for them.
- `pages/About.tsx` - RSP's shared `About` component, fed this extension's endpoints.
- `pages/Disclaimer.tsx` - the build-generated DISCLAIMER article.
- `pages/Landing.tsx` - a dev-only stub listing every feature, so the app can be exercised in
  `vite dev` without Polarion. An unknown or missing `?feature=` falls back to it.
- `services/useRemote.ts` - REST hook. **Convention: the UI always calls `/internal/*` (in-session);
  a `VITE_BEARER_TOKEN` in `vite dev` switches it to `/api/*`.**

`src/main/resources/plugin.xml` declares **two webapp contexts** (extension point
`com.polarion.portal.tomcat.webapps`): `admin-menu-organizer` for the REST API and
`admin-menu-organizer-app` for the React app and the menu icons. Adding a
`webapp/<name>/WEB-INF/web.xml` alone is not enough. The URLs in `hivemodule.xml` must point at a
real file (`.../ui/app/index.html?...`), not at a directory - `GenericUiServlet` rejects
extension-less paths.

## Conventions & gotchas

- **Jakarta, not javax.** All code is on `jakarta.*`, and the
  `polarion-compatibility-maven-plugin` fails the build when the bundle or a nested jar refers to a
  package Polarion 2606 rejects. `web.xml` descriptors use the Jakarta `web-app_6_1.xsd`.
- **Don't hardcode `Require-Bundle`** in `META-INF/MANIFEST.MF`. The list comes from the `generic`
  parent. Source keeps only `Bundle-Name`; the rest of the manifest is generated from the
  `maven-jar-plugin.*` properties in the pom.
- **Icons.** The administration section icon is
  `webapp/admin-menu-organizer-app/images/menu/30x30/_parent.svg` and the page icons live in
  `images/menu/16x16/`. `ui/src/assets/app-icon.svg` is a separate file: Vite inlines it into the
  bundle for the About page, and the About reference screenshot pins it.
- **`DISCLAIMER.md` is a build input.** `markdown2html-maven-plugin` converts it to
  `webapp/admin-menu-organizer-app/html/disclaimer.html` at `generate-resources`, which the
  Disclaimer page fetches. Editing the markdown changes the page.
- **Two parent plugin blocks are deliberately overridden**: `copy-vite-build` (restated with
  `changeDetection`, the replacement of the deprecated `overwrite` flag) and the compiler args
  (the parent's `-Alog4j.graalvm.*` options are unrecognized here). Maven merges plugin
  configuration, so both had to be overridden whole - keep them in step on every generic bump.
- **A visual test that resizes the viewport or parks the pointer must run last in its file.** Both
  outlive a test, because one browser page runs the whole file, and every reference captured after
  such a case would be taken under a layout it was not generated with.
- **No tests that assert log output.** Behavior is asserted through the effect, not through the
  logger. `src/test/resources/log4j2-test.xml` still switches the extension's own loggers to debug,
  with a Null appender: Polarion's `logger.debug(() -> ...)` never evaluates its lambda otherwise, so
  a failure inside one would surface only on a server with debug logging on.
- **OpenAPI**: `docs/openapi.json` is regenerated by the swagger-jakarta plugin on build, and CI
  fails when the build changes it. The file is formatted by a pre-commit hook, so CI installs
  pre-commit before building.
- **Generated files end with a newline.** A file written without one is rewritten by the
  end-of-file pre-commit hook, which aborts the commit.
- **Commits**: a pre-commit hook requires `user.email` to match
  `firstname.lastname@intechcore.com`. Breaking changes use `feat!: ...` or a `BREAKING CHANGE:`
  footer.
