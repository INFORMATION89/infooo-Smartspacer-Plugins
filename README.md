# Smartspacer plugins

Independent Android plugins for [Smartspacer](https://github.com/KieronQuinn/Smartspacer): Uber rides, Uber Eats orders and Transit GO trips, kept in one Gradle repository.

**Status:** Three separate Android apps in one repository. Uber Eats (`0.1.1`) and Transit GO (`1.3.1`) are alpha-stage imports: CI runs their unit tests, lint and release build, but live notifications, private layouts and the settings screens still need checks on a physical device. Uber rides (`1.1.0`) is the existing upstream-derived plugin.

## What it does

- `:uber` tracks an Uber ride and driver on the card.
- `:ubereats` tracks a food order from Uber Eats, or from the food-order section of the Uber app. The card shows status, restaurant or courier details, ETA or progress, and the courier photo when available. Tap it to open the order.
- `:transitgo` shows a Transit GO trip: the current instruction, route chip or step icon, next step, and arrival time or time left. Tap it to open the trip in Transit.

Uber and Uber Eats are different apps: `:uber` handles rides and `:ubereats` handles food orders. All three apps run on Android 10 (API 29) and later.

Transit GO reads Transit's private notification layout, so a Transit update can break the card until the observed view IDs are updated.

This is an independent community project, not affiliated with Uber, Transit or Smartspacer.

| Plugin | Gradle module | Application ID | Version |
|---|---|---|---|
| Uber (rides) | `:uber` | `com.kieronquinn.app.smartspacer.plugin.uber` | 1.1.0 |
| Uber Eats | `:ubereats` | `dev.marco.smartspacer.ubereats` | 0.1.1 (alpha) |
| Transit GO | `:transitgo` | `dev.marco.smartspacer.transitgo` | 1.3.1 |

Each plugin runs locally. It reads only its source app's notifications, keeps state in memory, and declares no Internet permission. Source notifications are never dismissed or changed.

## Try it

Install the APK from the matching GitHub release, or build one. Releases use separate tags: `uber-v<version>`, `ubereats-v<version>` and `transitgo-v<version>`.

```sh
git clone https://github.com/INFORMATION89/infooo-Smartspacer-Plugins.git
cd infooo-Smartspacer-Plugins
./gradlew :ubereats:assembleRelease
```

Install only APKs from this repository's releases. Do not turn off Play Protect to install a plugin. A CI-signed APK may fail to update an app signed with the release key.

## Documentation

| If you want to… | Read |
| --- | --- |
| Understand the plan | [plan.md](plan.md) |
| Read the engineering rules | [rules.md](rules.md) |
| Pick up development | [continue.md](continue.md) |
| Work on one plugin | [plugins/ubereats](plugins/ubereats/AGENTS.md), [plugins/transitgo](plugins/transitgo/AGENTS.md) |
| See how the monorepo was made | [docs/MIGRATION.md](docs/MIGRATION.md) |

## Development

Install JDK 21 and Android SDK platform 37, then run commands from the repository root.

```bash
./gradlew :uber:assembleDebug
./gradlew :ubereats:testDebugUnitTest :ubereats:lintRelease :ubereats:assembleRelease
./gradlew :transitgo:testDebugUnitTest :transitgo:lintRelease :transitgo:assembleRelease
```

On Windows PowerShell, use `gradlew.bat` with the same tasks.

APKs land in `apks/` for Uber rides, `plugins/ubereats/app/build/outputs/apk/` for Uber Eats and `plugins/transitgo/app/build/outputs/apk/` for Transit GO.

GitHub Actions runs each module's unit-test task, release lint for all three apps and an independent APK build. Only `:ubereats` and `:transitgo` have unit tests today; the `:uber` test task runs with no imported tests. CI uploads `uber-rides-plugin`, `uber-eats-plugin` and `transit-go-plugin` artifacts. These are CI test builds that may use a debug key; official releases come from the tag workflows.

Read [AGENTS.md](AGENTS.md) before changing code.

## License

GPL-3.0. See [LICENSE](LICENSE). The `:uber`, `:shared` and `:systemstubs` modules keep their upstream attribution.
