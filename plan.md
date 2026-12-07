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


## Owner decision — Transit GO settings feasibility pilot and Micrographics (2026-12-07)

**Status: design direction approved; implementation NOT authorized.** This section supersedes earlier settings rollout instructions where they conflict. Historical findings remain for reference. Do not merge PR #6 or #7 as part of this decision.

### Approved settings recovery scope

- Use the original Transit GO and Uber Eats settings designs on main at 87a730e as the visual baseline. Transit GO is the only implementation candidate for the feasibility pilot; Uber Eats and Uber Rides remain unchanged. Do not carry the Uber progress feature into this pilot.
- Retain a small shared presentation-only settings module, but extract approved components rather than redesigning the screens. Plugin-specific preferences, notification handling, persistence, strings, sample/live state, actions and target construction remain owned by each plugin.
- Use the official Smartspacer SDK client renderer for preview content only, inside the original outer presentation. Preserve the translucent progressive Haze header, Google Sans Text typography subject to redistribution review, Material 3 Expressive rows/shapes, dynamic colors, section hierarchy, preview surface and example label, and the SourceCode pill with its pull-to-open animation and tap action.
- Preserve existing individual title/icon/subtitle transitions; if the official renderer cannot support them with a small lifecycle-safe solution, document the observed limitation and alternatives, and obtain owner approval before changing the interaction contract. Do not introduce a rendering or animation framework, simulate the Smartspacer preview, or use SDK-internal view IDs as a fragile production dependency.
- Transit feasibility must be demonstrated and accepted before any wider settings rollout. The next project priority is planning the Micrographics target, not automatically migrating other plugins.

### Design audit and evidence

- Original Transit baseline: plugins/transitgo/app/src/main/java/dev/marco/smartspacer/transitgo/TransitGoSettingsScreen.kt, SettingsComponents.kt, SettingsTheme.kt, SettingsMotion.kt, SettingsPreview.kt and TransitGoSettingsTokens.kt on main.
- PR #6 (5b68fdec) replaces those components with settings-ui/src/main/java/dev/infooo/smartspacer/settings/SettingsUi.kt: MaterialExpressiveTheme and official renderer remain, but the shared theme omits the original typography, Haze uses fixed 24dp blur, the SourceCode pill becomes a generic link row, icon containers and individual transitions are lost, and preview updates use whole-target AnimatedContent. Treat this as renderer/model reference, not approved visual baseline.
- PR #7 (11aef7aa) restores the Uber-specific original-style screen, but it is not the unified solution and uses a custom preview. Its interface-refix plan records prior renderer probes: sdk-client 1.2 hosted successfully on Android 17; outgoing overlay reattachment crashed after SDK child lifecycle destruction; incoming-only animation avoided the crash but did not establish full per-field parity. Reuse this evidence, not the failed implementation.
- Reported white icons: inspect source bitmap alpha/color, SDK Icon.shouldTint flags, actual renderer tint, and host contrast independently. Route chips/app icons intended to retain color must not be flattened by monochrome tint. Root cause is not confirmed.
- Preview safety: use stable synthetic target IDs; remove pending intents, tap actions (including nested/primary/subtitle/supplemental actions), source notification keys and metadata. A null interaction listener alone does not prevent actions. Use production target-building path where practical without mutating notification state; live/sample labels remain accurate.
- Review bundled font/assets and dependency licenses before redistributing. No new dependencies without justification and licensing review.

### Transit GO pilot acceptance gates (future authorization required)

1. Capture original settings baseline on the same device/theme/density; identify exact differences before editing. Establish the SDK version and renderer measurement constraints.
2. Prove native target preview inside the original container with correct dimensions, clipping, color/tint, route chip and step icon behavior, light/dark/dynamic theme and long EN/ES labels. Check unchanged fields, incoming/outgoing transition behavior, rapid toggles, lifecycle recreation and absence of action side effects. Do not claim exact parity without device evidence.
3. Preserve settings controls and semantics (route chip, extra arrival/time-left/none, hide notification, notification access) and persistence, permissions, listener behavior and actual trip targets. SourceCode pill remains tappable and retains pull gesture; header blur and visual hierarchy match baseline.
4. Extract only the smallest approved reusable presentation components. Reuse maintained Material APIs, MotionScheme and Haze; use named design tokens where appropriate, not random duplicate values or speculative abstractions. Do not change Uber/Eats or production notification contracts.
5. Run focused Transit/shared module tests, lint and build locally if available; then one consolidated required CI run per approved implementation batch. Preserve coverage, don't rerun successful jobs without reason. Device-only checks remain distinct from CI.
6. Stop if parity, safety, or renderer support cannot be established within the small pilot scope. Report evidence and ask the owner to decide any visible compromises. Owner visual/functional approval required before completion and any future rollout.

### Agent coordination

Opus is technical lead: architecture, sequencing, complex debugging, review, approval gates and final diff/validation review. Delegate every suitable task to Sonnet (including routine source inspection, documentation, implementation and focused tests when authorized). Use bounded tasks with acceptance criteria, avoid overlapping edits, reuse previous findings, batch changes, and report blockers. Do not assume subagents are available; if unavailable, report that limitation. Read repository and plugin rules; prohibit custom frameworks where maintained alternatives exist, unexplained hardcoded UI values, duplicated components/motion, unapproved architecture changes, speculative abstractions, unreviewed licenses, excessive CI, and implementation without acceptance criteria.

## Micrographics target — approved concept, planned after Transit pilot

**No implementation authorization.** Separate plugin in this collection, not a standalone widget app or a Smartspacer fork. Planning can be prepared without touching existing plugins.

- Two-line compact RemoteViews target, approximately 56dp conservative starting height; actual host constraints require device verification. Date and weather header, contextual calendar secondary line, no redundant clock, no background or blur. Inspired by Nothing Micrographics using original or appropriately licensed graphical assets; Geist Mono (OFL 1.1, verify notices before distribution).
- Phase 1 after explicit authorization: isolated static rendering proof with no new permissions, services, weather API or calendar integration; filled date/outlined month shapes, temperature/weather graphics, event countdown bracket, transparent background, foreground contrast and basic target fallback. Use native XML views/drawables and small licensed/original assets; no custom framework.
- Gate: verify target discovery, native Pixel lock screen, supported Smartspacer widget, AOD where supported, two-line size and clipping, font, tint/light/dark backgrounds, tap behavior and fallback. Native RemoteViews support is experimental; report host-specific failure rather than redesigning or expanding scope silently.
- Phase 2 only after visual feasibility sign-off: localized date, existing accessible weather provider if feasible, calendar permission and upcoming/ongoing/free states, countdown, tap actions. No tasks integration, advanced customization, redundant clock, backend or background blur. Reuse approved shared settings and renderer only where compatible. Confirm data-source and permission choices separately.
- Keep independent application identity, build/release artifacts and plugin behavior; no release/version/signing changes without approval.

Made by ChatGPT
