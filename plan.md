# Monorepo Migration and Maintenance Plan

## Purpose

Consolidate the maintained Smartspacer plugins into one Gradle repository without turning them into one application or coupling their product logic.

## Architecture decisions

- Preserve `:uber` as the existing Uber ride-tracking plugin.
- Add `:ubereats` for Uber Eats food orders and `:transitgo` for Transit GO.
- Place the new standalone app modules under `plugins/ubereats/app` and `plugins/transitgo/app`.
- Keep independent application IDs, namespaces, version codes, settings, resources, notification listeners, release tags, and APKs.
- Keep the existing `:shared` module scoped to `:uber`. Do not share code with the new plugins until there is a tested, stable API.
- Use one root Gradle wrapper, one plugin version catalog/configuration surface, one CI entry point, and per-plugin release workflows.
- Preserve the old repositories and their Git histories as source archives. The migration commit records the imported tree; it does not rewrite the source repositories' commit histories into this repository.

## Audit summary

### Existing monorepo

- The repository already contains the original `:uber`, `:shared`, and `:systemstubs` modules.
- Its Gradle wrapper is already Gradle 9.4.1 and the root Android/Kotlin plugins are already at the versions used by the two standalone apps.
- The existing `:uber` is the upstream-derived ride plugin; it must not be replaced by Uber Eats.

### Transit GO

- Source: `INFORMATION89/Transit-GO-Smartspacer`, branch `fix/privacy-safe-diagnostics`.
- Privacy diagnostics, notification contract, unit test foundation, bitmap bounds, settings extraction, and build/test/lint workflow are already implemented in that branch.
- The parser still depends on Transit-owned `bigContentView` and private RemoteViews IDs. This is inherently fragile and needs device validation after Transit updates.
- Existing tests cover package/channel filtering, live-trip classification, bike wording, notification removal matching, and visible-state comparison. Dedicated listener lifecycle and RemoteViews parsing tests are still missing.
- Bike wording currently recognizes only the tested English and Spanish forms; unknown text should remain unchanged.
- Device validation is required for the actual card dimensions, text clipping, route chip, step icon, live trip updates, and the settings screen.

### Uber Eats

- Source: `INFORMATION89/UberEats-Smartspacer`, branch `main`, version `0.1.1` / versionCode `101`.
- It is a native Kotlin/Compose plugin that reads notifications from `com.ubercab.eats` and `com.ubercab`, and has no Internet permission in its manifest.
- During migration, raw debug logging was removed: notification extra values and the full notification key are no longer logged; parse failures log only the exception type; removal callbacks filter to supported Uber packages.
- Order detection still uses notification categories, flags, channel names, and English/Spanish words to distinguish food orders from rides and promotions. This needs a parser boundary and sanitized fixtures before expanding supported-language claims.
- The settings implementation remains concentrated in a large `SettingsActivity.kt`. Modularize it without redesigning the existing screen.
- No automated test source set was present in the standalone repository. Add tests for parser scoring, source-package filtering, food-versus-ride classification, ETA-only updates, removal/reconnection, and candidate selection.
- The standalone README explicitly states that version 0.1.1 has not yet been validated with a real order. Keep that limitation visible until a real order is tested.

## Findings and priorities

### P1 — Complete the monorepo Gradle migration <sub>Implemented; CI passed</sub>

The root Gradle build now includes the existing `:uber` module plus independent `:ubereats` and `:transitgo` applications under `plugins/`. The root Kotlin Compose compiler plugin is registered centrally. The root workflow runs available tests and lint, builds all three applications, and uploads a separate artifact for each.

Build plugin suite [#10](https://github.com/INFORMATION89/infooo-Smartspacer-Plugins/actions/runs/45717957032) completed successfully: unit tests, lint for all three apps, all APK builds, and all three artifact uploads passed. It produced `uber-rides-plugin`, `uber-eats-plugin`, and `transit-go-plugin`.

The source repositories' wrappers and root Gradle files were not copied. The monorepo owns the root wrapper and settings. The newest code revision adds pure-Kotlin Uber Eats classification/scoring tests; Build suite #12 attempt 2 has passed tests and is still running lint/build. The original `:uber` module has no imported unit-test source set.

### P1 — Uber Eats notification diagnostics

**Implemented during migration.** Do not restore raw extras values, order text, full notification keys, courier information, or exception stack traces in Logcat.

### P1 — Validate Uber Eats order classification

The Uber app hosts both rides and food orders. Current heuristics may fail as Uber changes channel IDs, notification categories, or wording. Add sanitized fixtures before modifying scoring; avoid treating a ride as a food order.

### P1 — Validate Transit GO private RemoteViews integration

Transit does not provide a public GO trip API, so the plugin reads private notification layout IDs. Missing or renamed views must degrade gracefully. Keep the IDs centralized and verify at least one real Transit build/device after updates.

### P2 — Automated test coverage

- Add Uber Eats parser/state unit tests; currently none exist.
- Extend Transit GO tests to listener lifecycle and parsing boundaries.
- Keep fixtures synthetic and free of real names, routes, locations, orders, photos, or notification keys.

### P2 — Uber Eats settings maintainability

The standalone Uber Eats settings screen is a large Compose file combining lifecycle, screen composition, preview, motion, rows, and theme. Split it into focused files while preserving current behavior and preferences. Do not extract a shared settings library just to avoid duplication before both screens have stabilized.

### P2 — Device and visual validation

Verify settings themes, dynamic colors, long translations, preference persistence, notification-access navigation, gesture interactions, and RemoteViews rendering on physical devices.

### P3 — Shared code and dependency alignment

Only after behavioral parity and ownership are clear, consider sharing Compose UI tokens/components or test utilities. Do not share notification parsers or product-specific settings state. Review dependency version drift as a separate change, not as a migration side effect.

## Acceptance criteria

- `:uber`, `:ubereats`, and `:transitgo` build as separate Android applications from the root project.
- Each plugin retains its original application ID, namespace, version, provider authority, notification listener, preferences, and release identity.
- CI runs tests, lint, and a build for all maintained modules with separate APK artifacts.
- Release workflows are isolated by tag prefix and never upload the wrong plugin.
- No new Internet permission, analytics, telemetry, or shared product-data service is introduced.
- Uber Eats diagnostics no longer reveal raw notification/order content.
- Module READMEs and root README explain installation, build commands, privacy, and version state accurately.
- The original standalone repositories remain available and are not deleted or archived.
- No release tags, version bumps, signing changes, or publications occur without approval.

## Out of scope

- Rewriting the plugins.
- Replacing the original Uber ride plugin with Uber Eats.
- Combining plugin applications into one APK.
- Introducing a cross-plugin runtime dependency or backend.
- Publishing releases as part of the move.


## Audit progress — 2026-11-25

### Confirmed in the migration branch

- Root Gradle settings include `:uber`, `:ubereats`, and `:transitgo`; the two imported apps are mapped to `plugins/<plugin>/app`.
- Root repositories are centralized through `dependencyResolutionManagement`; inspected existing `:uber`, `:shared`, and `:systemstubs` build files do not declare their own repositories.
- The original `:uber` application ID, namespace, version, provider and notification-provider components remain present.
- Uber Eats and Transit GO retain separate application IDs, namespaces, Smartspacer target authorities, notification-listener services, local settings and version metadata.
- The two imported manifests declare package-visibility `<queries>` only; no `<uses-permission>` declaration was found in either imported manifest.
- Notification listeners filter source packages before parsing. Transit GO additionally checks the `go_mode` channel using short-circuit package filtering.
- Uber Eats and Transit GO clear in-memory state on listener disconnection; removal callbacks are scoped to supported source notifications.
- Transit GO diagnostics log structural booleans/flags only. Uber Eats diagnostics log package/channel/category/flags and extra key/type names, not extra values, notification content, or the full StatusBarNotification key.
- Release workflows use distinct tag prefixes and only copy the intended plugin APK. No tag or release has been created as part of this migration.

### CI evidence

- PR workflow run [#3](https://github.com/INFORMATION89/infooo-Smartspacer-Plugins/actions/runs/45716316251) completed successfully. Unit tests, lint, the three plugin builds, and all three artifact uploads passed.
- The artifacts were `uber-rides-plugin`, `uber-eats-plugin`, and `transit-go-plugin`.
- The original `:uber` module has no imported unit-test source set. The final pre-merge workflow invoked its test task, ran release lint for all three apps, built all three APKs, and uploaded each artifact. Build plugin suite #21 passed; see the merge-completion record below.

### Remaining audit findings

- Uber Eats still has a large, concentrated `SettingsActivity.kt`; refactor it in a separate behavior-preserving task after migration validation.
- Uber Eats now has pure-Kotlin tests for bounded notification-key storage, food-channel/text classification, English/Spanish wording, mixed food-and-ride rejection, and current score weights. Android notification event integration (ETA-only updates, candidate selection, removals/reconnection) still needs synthetic adapter/state tests.
- **Addressed in the migration branch:** Uber Eats candidates are capped at 16; remembered food-order keys are capped at 32; both expire after 12 hours. Tests cover remembered-key expiry, capacity, refresh, removal and clearing.
- Transit GO relies on private Transit RemoteViews layouts and resource IDs. This remains inherently fragile and requires real-device validation after Transit app updates.
- Both apps require real notification/device checks; successful CI does not validate live order/trip behavior, RemoteViews rendering, screen density, settings gestures, or preference persistence.
- New `plugin.json` download URLs are intended for future monorepo releases. Do not treat the new plugins as published until their respective release tags and signed APK assets exist.

### Migration documentation correction

The root `continue.md` now reflects that Gradle module wiring and the initial CI workflow are already present. Its remaining steps focus on final CI/artifact verification, audit completion, documentation accuracy and device validation.


## Audit update — 2026-11-25

- Before merge, PR #2 was open and mergeable. Its final pre-merge head was exactly up to date with `main` (21 commits ahead, 0 behind).
- No PR comments, submitted reviews, or inline review threads were present at audit time.
- Added `:uber:testDebugUnitTest` to the root test step so CI invokes tests for all three Android apps. Only `:ubereats` and `:transitgo` currently contain unit-test source sets; `:uber` has no tests to execute.
- Added a synthetic Uber Eats classifier regression for mixed food and ride wording from the Uber app.
- Workflow path filters now run the full plugin suite for source, build-configuration, shared-settings, and workflow changes. Documentation-only updates are excluded so they do not consume a full Android CI run.
- Static review confirmed distinct application IDs, provider authorities, notification listener components, and version metadata for all three apps; imported manifests contain only package-visibility queries and no Internet permission. No cross-plugin runtime dependency was found.
- Uber Eats filters by supported source package before parsing and scopes removal callbacks; Transit GO filters by package and `go_mode` channel before parsing. Both clear in-memory state on listener disconnection. Diagnostics inspected do not log notification content or full notification keys.
- Remaining device-only validation is documented above. Do not claim live notification behavior, private Transit RemoteViews compatibility, UI rendering, or settings persistence as validated by CI.
- Final pre-merge head `d9d6004196204eaeced42af759cf4a24485523ac` passed Build plugin suite #21. PR #2 was then merged as `51d0550b0d29bab3376cccee96949f730c76591e`.


## Merge completion — 2026-11-25

- PR #2 was merged into `main` with merge commit `51d0550b0d29bab3376cccee96949f730c76591e`.
- Final pre-merge validation: [Build plugin suite #21](https://github.com/INFORMATION89/infooo-Smartspacer-Plugins/actions/runs/45719944978) passed all three test tasks, Android Lint for all three apps, all three APK builds, and uploads for `uber-rides-plugin`, `uber-eats-plugin`, and `transit-go-plugin`.
- No release tags or releases were created. The source repositories were not archived or deleted.
- Remaining follow-up: update the source repositories' remotes/workflows to point to the monorepo locations and decide separately whether to close the original repositories. Physical-device and extended notification-adapter tests remain release-readiness follow-up; CI did not perform those checks.


## Settings unification and Uber ride progress — 2026-11-27

> Historical implementation plan. For active recovery work, follow the 2026-11-29 Interface recovery section below; its implementation sequence and validation gates supersede conflicting instructions here.

### Shared settings direction

The settings refactor is being developed in draft [PR #6](https://github.com/INFORMATION89/infooo-Smartspacer-Plugins/pull/6), branch `refactor/shared-expressive-settings`. It is not merged.

- Introduce `:settings-ui` as the shared presentation layer for plugin settings. Keep plugin-specific preference storage, behavior, notification parsing and product logic inside each plugin.
- Use Material 3 Expressive components and motion for settings. Haze is the sole custom visual treatment and is limited to the translucent/blurred top app bar.
- Preserve the existing preview and its transitions, but render the actual Smartspacer target model through the official `SmartspacerView` renderer. Do not recreate Smartspacer cards with custom Compose layouts.
- Build previews through the same target-building path as production where practical. Preview targets must omit production actions/notification metadata and must never mutate production state or trigger real actions.
- Show live target data when an active notification/order/trip exists; otherwise use clearly labelled synthetic example data. Settings changes should refresh the preview and animate state transitions.
- Preserve existing preference semantics, permission flows and notification behavior. Share presentation components, not product-specific state or parsers.
- Reduce duplicated settings code now that the plugins live in one monorepo, without coupling their runtime behavior.

### Scope and status by plugin

- Uber Eats and Transit GO have been refactored to consume the shared settings UI in the PR branch. Their notification and product behavior is intended to remain unchanged.
- The shared module and those integrations still require full build and visual/device validation. Unit tests and lint were reported passing in the initial PR checks; do not treat that as proof that all APK builds or visual behavior are validated.
- PR #6 remains a draft and must not be merged until the remaining technical/API checks and validation are complete.

### Uber ride plugin — agreed settings and progress scope

The root `:uber` plugin is distinct from Uber Eats. It consumes Uber ride notifications through Smartspacer's `SmartspacerNotificationProvider`; it does not need its own `NotificationListenerService` or a duplicate notification-access permission screen. Smartspacer owns notification access and delivery. Keep the existing notification parsing and trip-state processing intact.

The agreed Uber settings scope is deliberately small:

- Keep the existing per-Target-instance configuration model. Smartspacer supports multiple instances of a Target; each instance's configuration must remain independently addressable and must not be converted into one global plugin preference.
- Preserve the current **Show Dynamic Information** preference and its exact behavior.
- Preserve the current **Hide Notification** preference and its exact behavior.
- Add the settings page using `:settings-ui`, Material 3 Expressive and the shared Smartspacer-rendered preview.
- Do not add redundant notification permission controls or extra functional preferences.
- Show the real trip progress as a numeric percentage on the Uber card whenever a valid progress value is available. No fabricated or time-based progress. If no valid value is supplied, omit the percentage rather than displaying a guessed value.
- Keep the existing visual progress track/vehicle rendering. The percentage should be derived from the same normalized progress value (0.0–1.0), formatted as a percentage, and updated from actual notification data. Any animation may interpolate between received values but must not create progress independently.
- Use representative synthetic trip data for the preview when no live trip exists; preview interactions must not affect a real trip.

### Uber progress implementation findings

Inspection of the Uber ride plugin on the PR branch found that the notification pipeline already extracts a normalized progress value and `TargetRenderer.drawProgress` uses it to draw the progress track and vehicle position. The card does not yet expose that value as a numeric percentage. The implementation should reuse this existing source of truth and trace the value through the notification data, target model/template and renderer rather than introduce a second progress calculation.

### Next implementation and validation steps

1. Complete a focused audit of Uber's per-instance configuration activity, preference keys/storage and target construction before changing the UI.
2. Trace the existing progress field from `UberNotificationProvider` through `NotificationRepository` and the target data model to `TargetRenderer`; identify the narrowest place to expose a percentage without changing trip parsing.
3. Implement the Uber settings activity with the two existing preferences, per-instance persistence, and shared preview.
4. Add the numeric percentage to the real Uber card using the existing valid progress value. Define and test null, out-of-range and boundary handling (clamp only for presentation; do not invent missing values).
5. Add or update unit tests for progress conversion/formatting and state propagation where the existing architecture permits.
6. Run focused local checks while iterating, then one consolidated full CI run for the coherent change batch. Do not reduce required coverage to save CI runs; seek approval before any additional full run beyond one consolidated follow-up.
7. Perform visual and real-notification device validation for per-instance settings persistence, preview fidelity, percentage updates, missing-progress behavior and existing Hide Notification behavior. CI alone does not establish these behaviors.
8. Update this plan and the PR description with verified results; keep the PR in draft until validation is complete.

**Current status at this plan update:** the scope and implementation direction above are agreed. The Uber settings page and numeric percentage have not yet been implemented or validated. No merge, release, version bump or publication is authorized by this plan update.


## Interface recovery and behavior-preserving settings refactor — 2026-11-29

**Active implementation branch:** `interface-refix`. This section supersedes the implementation strategy and status in “Settings unification and Uber ride progress — 2026-11-27” where they conflict. Retain that section as historical context and preserve its agreed functional requirements. PR #6 is a reference for individual useful changes, not the visual baseline or a branch to merge wholesale.

### Device feedback and scope

The owner tested the PR #6 APKs from Build plugin suite #44 on a device. Uber Rides and Transit GO exhibited layout/preview regressions, including excessive vertical space, duplicate titles, an incorrectly integrated Smartspacer preview, and loss of the established expressive presentation. The older Uber Eats installation remains the owner's visual reference; its PR #6 replacement has not been device-tested. The owner also reported inferior transitions and loss of the translucent header and Source code pill. CI #44 passed tests, lint, builds and artifact uploads, but did not establish visual parity.

The requested work is an audit and behavior-preserving cleanup of the existing good interfaces, with the official Smartspacer renderer replacing only the simulated card content. Do not redesign screens or treat the generic PR #6 settings implementation as the desired appearance.

### Non-negotiable UI contract

- Preserve the original Material 3 Expressive appearance, dynamic colors, typography, shapes, icon containers, switch state indicators, layout hierarchy, accessibility, localization and spacing.
- Preserve the existing translucent/blurred Haze header, edge-to-edge insets, scroll behavior and transitions. Haze remains limited to the header treatment.
- Preserve the original preview container, transitions, interaction model, example scenarios and settings-driven animations. Replace only the representation of the Smartspacer card with the official renderer; do not replace the surrounding Compose interface or reconstruct a fake card.
- Preserve the Source code pill, its version information, destination and placement.
- Preserve existing preference semantics, defaults, persistence, permission/navigation flows, plugin boundaries and notification behavior. Do not simplify the interface merely to make a shared abstraction easier.
- Use supported Material 3 Expressive components when they can preserve the existing visual and interaction contract. Document why any custom component should remain; do not assume every custom component is unnecessary.
- Apply root/local rules, including no hardcoding, privacy and verification budget. No dependency/toolchain upgrades, signing changes, app ID changes, release/version changes or unrelated feature work.

### Ordered Codex implementation tasks

**IR-00 — Establish the baseline (first task; audit only).**
Read root AGENTS.md, rules.md, CLAUDE.md, continue.md and relevant plugin-local instructions. Inspect the actual branch head, main, PR #6 history and imported source provenance. Identify the last known pre-regression settings implementation separately for Uber Eats and Transit GO; record immutable commit SHAs, file paths, dependency versions and differences from interface-refix. The owner-provided older Uber Eats screenshot is a visual reference, not proof of an exact commit. Confirm which baseline is present in the working tree. Do not reset, force-push, blindly revert, overwrite unrelated changes or assume a baseline SHA. Record unresolved differences and a change-specific checklist in this plan before proceeding.

**IR-01 — Audit the original screens.**
Inventory header/Haze and insets, theme/tokens, preference rows, shape/icon/switch treatments, Source code pill, preview scenarios, animations and lifecycle/state boundaries. Identify actual duplication, oversized files, obsolete/custom implementations with supported Expressive equivalents, and opportunities for narrower dependencies. For every proposed replacement explain why it preserves appearance and behavior. Separate confirmed defects from stylistic preferences. Do not modify UI in this task.

**IR-02 — Establish renderer feasibility in isolation.**
Inspect the actual Smartspacer SDK version and official SmartspacerView API/source. Determine correct target construction, measurement, layout, density, theme, AndroidView lifecycle/update behavior and safe interaction handling. Investigate why PR #6 showed tiny or duplicated preview content. Design a narrow adapter that renders the production-equivalent target once, inside the original preview container and animation boundaries. Use live data when available and labelled synthetic scenarios otherwise; remove real pending intents, notification keys and sensitive metadata. Preview interactions must not invoke real actions or mutate production state. If the renderer cannot meet the visual contract, document the incompatibility and stop that integration rather than inventing a card or replacing the screen.

**IR-03 — Integrate one preview without redesign.**
Start with Uber Eats as the visual reference. Make the smallest renderer-only change; preserve outer layout, Haze, controls, source pill, motion and sample scenarios. Verify target dimensions, text clipping, duplicate content, theme/density changes and preview refresh. Compare with the baseline in the same device/configuration when available. Keep the renderer integration isolated and reviewable. Do not extract a shared settings library yet. Repeat for Transit GO only after the first integration is structurally sound; physical-device parity remains a separate required gate.

**IR-04 — Behavior-preserving cleanup and sharing.**
Split large settings files into focused lifecycle/navigation, screen composition, preview, components/theme and motion files as justified. Extract only demonstrated equivalent presentation components after baseline comparison and parity evidence; keep plugin-specific resources, state, preferences, notification parsing and product behavior owned by each app. Review API, theming, lifecycle and dependency costs before introducing or retaining :settings-ui. Preserve existing animation parameters and visual treatments. Do not replace both screens with a generic scaffold. Keep each extraction small, reviewable and reversible.

**IR-05 — Uber Rides settings.**
Build the settings destination in the established original Expressive design, including translucent header, preview motion and Source code pill. Read Uber-specific instructions and audit existing configuration before editing. Retain per-Smartspacer-Target-instance storage and the exact two preferences: Show Dynamic Information and Hide Notification. No duplicate notification-access permission UI or extra functional preferences; Smartspacer owns delivery. Reuse the verified renderer/presentation components only where appropriate.

**IR-06 — Recover useful functional fixes from PR #6.**
Review and selectively port the numeric Uber trip progress and privacy-safe diagnostics changes, with focused tests. Use the existing normalized notification progress as the single source of truth; omit missing/non-finite progress, handle boundaries/out-of-range values explicitly, and preserve the original track/vehicle rendering. Never fabricate progress or log sensitive notification content. Do not cherry-pick the complete UI rewrite. Review the final diff for unintended product changes.

**IR-07 — Verification and handoff.**
Use focused module tests/lint/builds locally during iteration, then batch the coherent changes for one full required CI run. Preserve required coverage; do not run repeated full suites without approval. Inspect APK sizes and dependency differences if relevant, but keep Debug/Release optimization separate from UI recovery. Produce three independent test APK artifacts. Record exact commit, checks, artifact locations, limitations and device-test results. Keep live/device checks NOT TESTED or DEFERRED until actually performed; a passing build does not close the visual acceptance gate. Do not merge PR #6 or interface-refix into main, publish, tag or bump versions without owner approval.

### Acceptance checklist (required before merge)

- [ ] Baseline commits and file inventory recorded; unrelated changes preserved.
- [ ] Original Uber Eats and Transit GO header blur/translucency, scroll behavior, spacing, hierarchy, colors, expressive shapes/icon containers, switch indicators, transitions and Source code pill retained.
- [ ] No duplicate titles, excessive gaps, miniature/mis-measured cards or duplicated preview text; official renderer appears only within the established preview.
- [ ] Preview scenarios, transitions, live/sample switching and setting-driven refresh work; no production actions or sensitive preview metadata.
- [ ] Shared components demonstrably preserve visual/behavioral parity; no cross-plugin product-state or parser coupling.
- [ ] Uber Rides matches the established design and preserves two independent per-Target preferences and Smartspacer notification ownership.
- [ ] Numeric ride progress uses actual normalized values, handles missing/invalid inputs and preserves track/vehicle rendering; privacy regression checks pass.
- [ ] Light/dark and dynamic themes, scroll states, long/localized labels, display density, navigation and preference persistence checked against baseline on device.
- [ ] Live Uber ride, Uber Eats order and Transit GO trip behavior checked when available; unverified cases explicitly recorded.
- [ ] Focused tests and one consolidated required CI suite pass; independent APKs produced; final diff complies with applicable instructions and rules.
- [ ] Owner approves physical-device visual results before any merge.

**Execution status:** The owner scope update at the end of this document supersedes the renderer and progress implementation work below. The audit remains as historical context.

### IR-00 baseline audit — 2026-11-29

- Audited clean branch head `5cf98c41b7329888882cce1fce6c162cd50e00ee`; its parent is `main` at `87a730e47e3e3b903514fc47bd21198a3d34b0ab`. The branch's committed difference from that main revision is this recovery plan. The locally available PR #6 head is `5b68fdec2c310d88becb5f27f3bd84bcc2613814`.
- The last monorepo revision immediately before the shared-settings rewrite is `db080587e66eab68ce7a96995cf3c9c84690a0f5`, parent of rewrite `9267bac595a3e85bdc965fd7a9cdeb5389db98ba`. Both complete plugin app trees are identical between that pre-rewrite revision and the audited branch head (`git diff --quiet`); the original screens are already present in the working tree. This identifies a code baseline, not proof of the exact APK or appearance on the owner's device.
- **Uber Eats baseline:** `db080587e66eab68ce7a96995cf3c9c84690a0f5`, primarily `plugins/ubereats/app/src/main/java/dev/marco/smartspacer/ubereats/SettingsActivity.kt` (blob `85f691ccb39f47efce2f40a241802f5331003809`), with `Settings.kt`, app resources and `app/build.gradle.kts`. The screen includes Haze, scroll/insets, preview animation, dynamic theme and Source code interaction. The monorepo import is `ba7119d81e98473b5100fb8c676f70ad4fa5c789`; the local handoff identifies source repository `INFORMATION89/UberEats-Smartspacer` commit `3d1e6fea2e86945e9276086a2310e0565112b9c0`. The owner's older installation's exact commit and build configuration remain unknown.
- **Transit GO baseline:** the same pre-rewrite monorepo revision, with `SettingsActivity.kt`, `TransitGoSettingsScreen.kt`, `SettingsPreview.kt` (blob `11254cbc178eeae5a3f9b34fb59d3dbf38c042dc`), `SettingsComponents.kt`, `SettingsMotion.kt`, `SettingsTheme.kt`, `TransitGoSettingsTokens.kt`, `Settings.kt`, app resources and `app/build.gradle.kts`, under `plugins/transitgo/app/src/main/` as applicable. The same import commit brought in the plugin; its handoff identifies source repository `INFORMATION89/Transit-GO-Smartspacer`, branch `fix/privacy-safe-diagnostics`, commit `23cdbd42ce508f93e759bc7202c45837ff8a2e2b`. Source handoffs establish stated provenance; they do not establish device visual parity.
- Both baseline apps directly declare Smartspacer `sdk-plugin:1.1.2`, Compose BOM `2025.10.00`, Material 3 `1.5.0-rc01`, extended Material icons, Haze `1.7.3`, activity-compose `1.11.0` and core-ktx `1.13.1`. Root versions are AGP `9.2.1`, Kotlin/Compose compiler `2.4.0`, and Gradle `9.4.1`. PR #6 moves Compose/Haze dependencies into `:settings-ui` and adds `sdk-client:1.2`; its app build files also refer to root compile/min SDK values. The baseline does not contain `:settings-ui`.
- Rewrite `9267bac` replaced the Uber Eats settings implementation, removed the separated Transit settings screen/preview/components/theme/motion files, added the shared settings module and modified both target builders. PR #6 later changed shared app-bar behavior and other integration details. Those changes are reference material, not evidence that individual pieces preserve the baseline. No source files have been restored or overwritten in this audit.
- **Unresolved:** exact installed Uber Eats APK/commit, same-device baseline screenshots and configuration, renderer measurement and duplicate-content cause, actual visual parity, and live notification behavior. Device and live-notification checks are **NOT TESTED**. Locally available Git refs were inspected; remote freshness was not verified in this audit.

**Change-specific checklist for subsequent work:** preserve each plugin's independently owned IDs, preferences, navigation, notification/privacy behavior, localized resources and release identity; retain the baseline's visual hierarchy, Haze header, preview boundaries, motion and Source code interaction; use official renderer only after isolated feasibility and safe-action review; avoid dependency/toolchain upgrades or premature sharing; use focused tests/lint/builds for affected apps, then the planned consolidated CI gate; review the complete diff, manifests, resources and configuration; explicitly defer physical-device and live-data claims until tested.

**IR-00 verification:** documentation-only audit; no Android tests, lint, APK builds or CI were run. The baseline comparison covers plugin app trees, not proof of identical resolved dependencies, runtime behavior or device rendering. IR-01 must inventory behavior before UI changes.

### IR-01 screen inventory — 2026-11-29

- Both apps use edge-to-edge, a Material `LargeTopAppBar` with exit-until-collapsed nested scroll, a transparent bar with Haze over the list, scroll-dependent blur and shadow, status/navigation insets, and measured footer spacing. Both use dynamic light/dark colors on supported Android versions and Google Sans Text. The Source code pill shows `BuildConfig.VERSION_NAME`, opens its plugin's original source repository, and expands through a custom pull/flick gesture with haptics and a full-screen takeover. Preserve that destination and interaction until separately reviewed.
- Both use grouped rows with expressive icon shapes, animated icon badges and Material switches with a checked indicator; their extra options use Material segmented buttons. These standard controls already use supported components; no replacement has been shown to preserve the remaining custom shapes, icon animations, fading text, footer positioning or pull interaction. Retain those custom parts until a specific equivalent is demonstrated and tested.
- Both preview containers are rounded, tinted/outlined surfaces with animated size and a live/sample transition; the example label sits outside the card. Title, icon and subtitle have separate transitions, and the subtitle width animates. Uber Eats chooses courier/app/glyph icons and time/progress/none; Transit GO chooses route chip/step/app icons and arrival/time/none. Settings changes refresh the target and reroll examples only when appropriate; lock-screen hiding does not reroll the sample. Replacing all inner content with one renderer may not reproduce the independent inner transitions; this is an explicit IR-02/IR-03 parity question, not an approved removal.
- Each app owns a `settings` SharedPreferences file, with `hide_notification` defaulting true. Uber Eats owns `show_courier` default true and `card_extra` default `TIME_LEFT`; Transit GO owns `show_route_chip` default true and `card_extra` default `ARRIVAL`. Both refresh notification access on resume, request listener rebind when granted, and navigate to listener detail with a system-list fallback. Each setting change notifies its own Smartspacer provider. These are separate app stores and behaviors even where keys coincide.
- Uber Eats still combines lifecycle, screen, preview, gesture, components and theme in `SettingsActivity.kt`; Transit GO already separates Activity, screen, preview, components, gesture, theme and tokens. Their header, footer, theme, row and motion implementations are substantially similar, but plugin state, icon choices, labels, source URL, and preview content differ. A later Uber Eats file split can preserve existing calls and values; shared extraction needs a component-by-component API, resource, lifecycle, theming and device-parity review. No dependency removal or custom-to-Expressive replacement is justified by this static inventory alone.
- Confirmed reported regressions are the owner's observations on PR #6's suite #44 builds, not independently reproduced here. Baseline visual parity, accessibility, localization and gesture behavior remain **NOT TESTED** on a device. No UI changes or style judgments were made in IR-01.

### IR-02 renderer investigation — preliminary, not a feasibility approval

- PR #6's `SmartspacerTargetPreview` creates an `AndroidView` with `fillMaxWidth`, wraps it in `AnimatedContent` keyed by the whole target, applies an on-surface tint and disables text shadow, and omits the original preview surface. Its target builders use the production template while omitting tap actions and notification keys for preview. Concurrent old/new `AnimatedContent` instances during a transition are a possible explanation for temporary duplication, but the reported tiny/duplicate presentation has not been reproduced or causally established. In particular, do not assume this is the sole cause.
- The PR declares `com.kieronquinn.smartspacer:sdk-client:1.2`. The upstream [client build file](https://github.com/KieronQuinn/Smartspacer/blob/f2fd19849e4ac625a1815b58a711da5cf9a38685/sdk-client/build.gradle) declares those same Maven coordinates, and its [SmartspacerView source](https://github.com/KieronQuinn/Smartspacer/blob/f2fd19849e4ac625a1815b58a711da5cf9a38685/sdk-client/src/main/java/com/kieronquinn/app/smartspacer/sdk/client/views/SmartspacerView.kt) supports the four-argument `setTarget` used by the PR. The unrelated older Git tag `1.2` exposes a three-argument version; it must not be equated with Maven version 1.2. This resolves the apparent source-level mismatch, although the exact published binary has not been inspected locally.
- The coordinate-matching upstream source replaces child views in `setTarget`, reapplies on attachment, and initializes a blank target. Its page binding waits for the lifecycle to resume. Its interaction helper executes the action block when the listener is null, so **a null listener alone is not an action guard**. The basic template wires primary, subtitle and supplemental tap actions separately; omit all actions at every level and notification metadata. Use a synthetic stable target ID because the renderer's error path logs the target ID. Verify the exact artifact, lifecycle, tint, dimensions and accessibility.
- The [basic template layout](https://github.com/KieronQuinn/Smartspacer/blob/f2fd19849e4ac625a1815b58a711da5cf9a38685/sdk-client/src/main/res/layout/smartspace_page_template_basic.xml) uses match-parent width and height and vertically centers its children. PR #6 supplies width but no explicit height. This makes host constraints a plausible sizing factor, not a confirmed diagnosis; measure the actual rendered view and inner content at multiple widths, font scales and densities before choosing constraints. Lifecycle-driven asynchronous binding and overlapping animated instances also require direct observation.
- Candidate design, subject to feasibility: retain the existing outer surface, example label and live/sample transition; host one appropriately measured official view inside it, build a sanitized target from the same production path, and update only when the displayed target or tint changes. Evaluate inner per-field animations, sizing, density, clipping and theme against the original before integration. If the renderer cannot preserve the required contract, document the incompatibility and stop integration rather than substituting a simulated card or redesigning the screen.
- **Artifact confirmation:** Maven Central's published `sdk-client-1.2-sources.jar` (SHA-256 `8413b625c65fbfa720a20f596e630a2028683c209af9ce659c313189061644e4`) confirms the four-argument API, lifecycle-resumed binding and null-listener action behavior described above. Runtime measurement, animation and interaction remain an open gate; source inspection alone does not prove visual compatibility.
- The owner supplied a working Android SDK path and a device is connected. No renderer integration, visual test or live-notification test has yet been performed. Do not treat the earlier environment limitations as proof of a renderer incompatibility.
- **Isolated device measurement:** a separate temporary app with only a synthetic Basic target and the published client 1.2 rendered on the connected Android 17 device (1080 × 2400, 420 dpi), in landscape. At full width, wrap-content measured 2400 × 129 px; a 96 dp fixed-height host measured 2400 × 252 px; a 280 dp-wide wrap-content host measured 735 × 129 px. The renderer child matched each host's measured height. This demonstrates host constraints affect the available height; it does not reproduce PR #6's Compose layout or establish a cause, visual parity, clipping, font-scale behavior, update animation or action safety. The probe used no live data and was uninstalled after measurement. The configured emulator could not start because its hardware acceleration driver is not installed.
- A second temporary probe hosted the synthetic Basic target in Compose `AndroidView`, with `fillMaxWidth` inside a 280 dp-wide `Surface`. It measured 735 × 129 px with a matching child on the same device/configuration. This confirms that this simple Compose host produces the same measured height as the View host, not that PR #6's complete layout or original animated preview matches. The probe was uninstalled. The client rebuilds its child on `setTarget`, whereas the original previews animate title, icon and subtitle independently; preserving those distinct transitions through the official view remains unproven and must be resolved before IR-03 integration.
- A third synthetic probe tested AndroidX Transition 1.5.0 `Fade` and `ChangeBounds` around `SmartspacerView.setTarget` on the same phone. It crashed: the transition's overlay attempted to reattach a removed `SmartspacerBasicTemplatePageView` after its lifecycle reached `DESTROYED` (`IllegalStateException` in `BoundView.onAttachedToWindow`). This rules out that tested overlay approach, not every possible animation strategy. The temporary app was uninstalled. A replacement must avoid reattaching SDK child views and must demonstrate the original independent transitions; do not add this transition experiment to the plugin.
- A follow-up synthetic probe used incoming-only `Fade.IN` with `ChangeBounds`. It completed without the lifecycle crash, but instrumentation found a fade animator on the entire `SmartspacerBasicTemplatePageView`, not independent title/icon/subtitle animators. It therefore does not meet the owner's chosen transition contract. This result is limited to the tested synthetic text update and AndroidX Transition 1.5.0; the probe was uninstalled and no plugin animation was changed.
- Another synthetic probe restricted incoming-only fade to `TextView` instances and matched by instance instead of ID. It completed without crashing and logged three independent incoming text-view animators. This is a promising partial result, but it animates incoming views only: it does not establish outgoing crossfades, individual icon behavior, matching the original timing/springs, or preserving unchanged fields. It is not yet a parity-preserving adapter. The synthetic probe was uninstalled.
- Owner direction: retain the original individual transitions while investigating a compatible official renderer integration. Do not replace them with a whole-card transition without showing the trade-off and obtaining a new decision.

### Independent IR-06 work in progress — 2026-11-29

**Historical:** the numeric-progress implementation and its tests were removed after the owner narrowed the scope to the original settings design and a matching Uber settings screen. The privacy-safe diagnostic changes were retained to comply with repository rules.

- Recovered the Uber ride privacy fix: supported package filtering precedes parsing, raw debug dumps and full-key logging were removed, and parse/render failures log only exception types. Existing Smartspacer provider, trip parsing and per-instance preferences remain in place.
- Added a locale-aware numeric percentage from the existing progress value to the existing expanded image renderer, plus focused tests for missing, non-finite, boundary, rounding and out-of-range inputs. Non-finite progress now leaves the existing track empty. Owner direction: do not show progress when Show Dynamic Information is off; if enabled and image rendering fails, include a valid percentage in the basic fallback subtitle. Progress is passed through the existing in-memory target data for that fallback. Placement, overlap, runtime propagation and live notification behavior are **NOT TESTED**.
- Existing `UberTarget.onDismiss` delegates to `NotificationRepository.dismissNotification`, which calls Smartspacer's notification dismissal API. This predates these changes and conflicts with the current no-source-notification-dismissal rule. It remains a separate behavior decision; no dismissal behavior was changed in this batch.
- Progress parsing audit: the standard-notification path calls `getInt(EXTRA_PROGRESS, 0)` when a positive maximum exists, without checking whether the progress extra is present. If Android supplies a maximum without a progress value, this path would display 0%; whether that combination occurs in real supported notifications is unverified. The active UI-recovery plan requires the notification parser to remain intact, so this pre-existing ambiguity has not been silently changed. Resolve it with synthetic parser tests and an explicitly scoped parsing change before claiming missing-progress behavior is fully covered.
- Focused validation with the owner-provided Android SDK: `:uber:testDebugUnitTest`, `:uber:lintRelease`, and `:uber:assembleDebug` passed locally after the fallback implementation and preference test. An earlier `:uber:assembleRelease` compiled but packaging failed because the existing release signing configuration has no local `storeFile`; no signing identity was changed. These checks cover the current uncommitted Uber changes, not the remaining plan. Full three-plugin CI, visual checks and live notification tests remain pending.

### Uber settings audit (IR-05 preparation)

- `ConfigurationActivity` routes the existing activity alias to `nav_graph_configuration`. `ConfigurationFragment` reads `EXTRA_SMARTSPACER_ID`, shows a loading state and presents precisely the two existing switches. `ConfigurationViewModel` subscribes to `DataRepository` using that ID, defaults to `UberTargetData` (both true), updates that same per-instance record and notifies Smartspacer for that ID. `UberTarget` supports multiple instances and reads that same configuration. Any replacement must preserve this path and loading protection, not introduce a plugin-global store or notification-access screen.
- The owner chose to preserve the existing Show Dynamic Information semantics: hide progress when the switch is off, and show it on the basic card only as a fallback when the switch is on and image rendering fails. This decision supersedes the earlier unconditional-percentage wording.

Made by ChatGPT

## Owner scope update — Uber settings

Keep Uber Eats and Transit GO at their pre-PR #6 settings baseline. Add an Uber Rides settings screen in the same established Expressive style, without the renderer replacement or numeric-progress feature. Preserve per-Target configuration, the two existing preferences, their defaults, provider contracts and notification behavior. Keep privacy-safe diagnostics. Implement only in Uber, reusing established design choices without introducing a shared settings system. Verify the Uber debug unit task, release lint and debug APK; inspect the complete diff and defer live-notification and device visual claims until actually tested.

The Uber screen now uses the existing Expressive theme, Haze header, shaped switch rows, preview and Source code interaction. Its existing configuration model remains keyed by Target ID. On a connected phone, an isolated test installation showed one header and preserved different switch values for two synthetic Target IDs, including activity reuse; the test installation was removed. Uber release lint and debug APK build passed locally. The debug unit-test task has no source tests. The existing Uber Eats and Transit GO app trees remain unchanged. Live trip rendering, real notification behavior, long labels, dark theme and full visual parity are **NOT TESTED**. Full CI remains pending.

### Proposed follow-up PR

Use the pre-#6 Uber Eats and Transit GO screens and the matching Uber Rides screen from this branch as the visual baseline. Share presentation components that reproduce that baseline, including the Expressive theme, collapsing Haze header, shaped preference rows, and Source code pill. Keep preferences, navigation and notification handling owned by each plugin.

Prototype the official Smartspacer preview in one screen first. Keep the existing preview container and measure the layout and individual transitions against the baseline on the same device. Verify that live and sample previews update correctly and carry no production actions or notification metadata. The isolated probes above established basic rendering, but did not demonstrate parity for outgoing text, icon motion or unchanged fields. Review that trade-off before adopting the renderer across the apps.
