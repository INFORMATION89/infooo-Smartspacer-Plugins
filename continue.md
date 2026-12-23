# Continue development

Read [AGENTS.md](AGENTS.md), [rules.md](rules.md), [plan.md](plan.md), and [CLAUDE.md](CLAUDE.md) before changing code. For plugin-specific work, also read that plugin's local instructions and handoff.

## Current migration state

- Repository: `INFORMATION89/infooo-Smartspacer-Plugins`
- PR: [#2 — Move Uber Eats and Transit GO into the Smartspacer plugin monorepo](https://github.com/INFORMATION89/infooo-Smartspacer-Plugins/pull/2)
- Merged on 2026-11-25 into `main`.
- Merge commit: `51d0550b0d29bab3376cccee96949f730c76591e`.
- CI suite #21 passed tests, lint, all three APK builds, and all three artifact uploads.
- Preserve both original standalone repositories. Do not archive or delete them without explicit authorization.
- Remaining migration follow-up: update the source repositories' remotes/workflows to point to their monorepo paths, then decide separately whether to close those repositories.

## Architecture

- `:uber` remains the Uber rides plugin.
- `:ubereats` is the separate food-order app at `plugins/ubereats/app`.
- `:transitgo` is the separate Transit GO app at `plugins/transitgo/app`.
- `:shared` and `:systemstubs` remain part of the existing Uber rides implementation.
- The root Gradle settings include all five projects. The imported applications keep separate IDs, namespaces, provider authorities, notification listeners, preferences, resources, versions, and release workflows. There are no runtime dependencies between the three plugins.

## Migration and audit work

- Imported Transit GO from `INFORMATION89/Transit-GO-Smartspacer`, branch `fix/privacy-safe-diagnostics`, and Uber Eats from `INFORMATION89/UberEats-Smartspacer`, branch `main`.
- Centralized Gradle configuration and added root CI for tests, lint, three independent app builds, and three separate APK artifacts.
- CI invokes the unit-test task for all three apps. Uber Eats and Transit GO have unit tests; the existing Uber rides module has no imported test source set.
- Added an explicit synthetic regression case that rejects mixed food-and-ride wording from Uber's shared notification feed.
- Reviewed manifests, IDs, authorities, dependency boundaries, notification filtering/removal/disconnection, diagnostics, release tag scoping, APK output paths, and migration provenance.
- No release tags or releases have been created. The imported code is not device-validated: real order/trip notifications, Transit private RemoteViews, rendering, settings persistence, localization, and screen densities still need physical-device checks.

## Validation

The root workflow runs:

- `:uber:testDebugUnitTest`, `:ubereats:testDebugUnitTest`, and `:transitgo:testDebugUnitTest`.
- Release lint for all three modules.
- `:uber:assembleDebug`, `:ubereats:assembleRelease`, and `:transitgo:assembleRelease`.
- A distinct artifact upload for each app.

Final pre-merge validation is recorded in [Build plugin suite #21](https://github.com/INFORMATION89/infooo-Smartspacer-Plugins/actions/runs/45719944978), which passed the expanded test tasks, lint, all three builds, and all three artifact uploads. A CI pass does not replace the device checks listed above. Documentation-only changes are excluded from the full Android workflow; source, build configuration, shared settings, and workflow changes continue to trigger it.

## Device checks

Instrumented tests passed on a Pixel 7 running Android API 37 on 2026-12-23: `:transitgo` 3, `:ubereats` 3, `:micrographics` 6, `:uber` 1. They cover notification lifecycles, Target configuration reuse and Micrographics rendering. The Uber Eats (light and dark), Transit GO and Micrographics settings screens were also opened and captured with `adb screencap`; no layout breakage was visible and dynamic colors followed the system theme.

Still manual:

- Uber Eats: live food orders from both Uber apps, ETA-only updates, ride/promotion rejection, removal/reconnection, courier photo behavior, and settings persistence.
- Transit GO: active trip updates, route-chip/step-icon variants, trip completion, listener disconnection, and settings appearance/interactions.
- Both apps: localization, long text, and display-density/layout checks on physical devices.

## Release and source-repository boundaries

- Preserve current application IDs, namespaces, signing identity, release secrets, and individual versions.
- Do not push tags or publish releases.
- Do not archive or delete the source repositories.
- The remaining migration follow-up is to update local clones to use the monorepo and its `plugins/ubereats/app` or `plugins/transitgo/app` path, update source repository READMEs/workflows to point to the monorepo, and decide separately how to close the originals.

## Resume here — Micrographics pilot (2026-12-14)

- Branch `feat/micrographics-recovery`, a local worktree at `~/Developer/smartspacer-micrographics` on the owner's Mac. Uncommitted and unpushed.
- Plan, PR disposition and fixes: [plan.md](plan.md). Device checklist: [plugins/micrographics/README.md](plugins/micrographics/README.md).
- Direction: Micrographics first. Existing plugins' settings are not migrated until the pilot passes on a device. Phase D (real weather and calendar) is not approved.
- Pending: final Opus review, device acceptance, owner decisions in plan.md.
- No merge, release, tag, version bump or CI rerun without approval.

### Local verification (2026-12-14)

- JDK 17 or 21, Android SDK with platform 37. `sh gradlew` (the wrapper is not executable in a fresh worktree).
- Unit tests pass: `:uber` 4, `:ubereats` 16, `:transitgo` 11, `:micrographics` 52, `:settings-ui` 11.
- Emulator tests pass (API 36, AOSP image, arm64): `:micrographics` 6, `:ubereats` 3, `:transitgo` 3, `:uber` 1.
- `lintRelease` passes for the four apps. `assembleRelease` passes for Uber Eats, Transit GO and Micrographics; Uber's needs the release keystore.
- The CI workflow does not yet run `:micrographics`, `:settings-ui` or any emulator test.
- Not run: a Smartspacer host on the emulator (needs its APK downloaded, which needs owner approval).

_Updated by Claude Sonnet 5.5._
