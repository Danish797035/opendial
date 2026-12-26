# Contributing to OpenDial

Thanks for your interest! OpenDial is a small, offline-first dialer and contributions of all sizes are welcome.

## Ground rules

1. **Offline only.** Do not add the `INTERNET` permission, network libraries, ads, analytics, crash reporting or tracking SDKs.
2. **Clean-room.** Do not copy code, assets, icons, logos, sounds or branding from Jolt or any other proprietary dialer. Everything you contribute must be your own work or GPL-3.0-compatible with the source stated.
3. **By contributing, you agree** that your contributions are licensed under the GNU General Public License v3.0 (the same licence as this project).
4. Be respectful and constructive in issues and reviews.

## Reporting bugs

Please include:

- Phone model and Android version (and OEM skin, e.g. HyperOS, One UI, ColorOS)
- OpenDial version (menu → About OpenDial, or the APK file name)
- Steps to reproduce, expected vs. actual behaviour
- Whether OpenDial is set as the default dialer
- Logcat output if you can capture it (`adb logcat -s OpenDial AndroidRuntime Telecom`)

For call-related bugs, mention whether a SIM is inserted, whether the call is incoming/outgoing, and whether it happens on SIM 1 or SIM 2.

## Development setup

```bash
git clone https://github.com/Danish797035/opendial.git
cd opendial
# optional: echo "sdk.dir=/path/to/Android/Sdk" > local.properties
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

- JDK 17+ (JDK 21 recommended), Android SDK platform 37, build-tools 36+
- Kotlin 2.4.21, AGP 9.5.1, Compose BOM 2026.09.00 — versions live in `gradle/libs.versions.toml`
- No code generation, no KSP/kapt, no annotation processors

Before opening a pull request:

- `./gradlew assembleDebug` must succeed (and ideally `assembleRelease` too — it runs lint vital).
- `./gradlew testDebugUnitTest` must pass. JVM unit tests live in `app/src/test/java/com/danish/opendial/` (JUnit 4 + a real `org.json` test dependency, no Robolectric or device needed) and cover number normalisation, dial-pad settings normalisation/JSON round-trips and backup build/parse; CI runs them in the **Unit tests (JVM)** job of `.github/workflows/android.yml`.
- `python3 tools/repo_checks.py` must pass (offline permissions, forbidden dependencies, clean-room naming, version sync, secrets/binaries, dial-pad settings persistence and unit-test wiring). The same guards run in `.github/workflows/code-quality.yml`, which also publishes an informational Android Lint report.
- Review comments from CodeRabbit (configured in `.coderabbit.yaml`) are welcome but not mandatory; maintainers still decide merges.
- Keep new UI in Compose + Material 3 and reuse the existing custom vector drawables in `res/drawable` instead of pulling in `material-icons-extended`.
- Do not add new exported activities, services or receivers unless strictly required; explain why in the PR.
- Do not add new permissions without a clear on-device-only reason.

## Code style

- Kotlin official style (`kotlin.code.style=official`), 4-space indent, trailing commas in multi-line parameter lists are fine.
- Compose functions are `UpperCamelCase`; composables that emit UI are `@Composable fun SomethingScreen(...)`.
- Repositories are plain `object`/class singletons using content resolvers, `SQLiteOpenHelper` or `SharedPreferences`; avoid adding heavy DI/storage frameworks.
- User-visible strings: new strings should be added to `res/values/strings.xml` where practical; older screens still contain inline strings and migrations are welcome.
- Never log phone numbers, contact names or note contents.

## Good first issues

- Add DTMF in-call dial pad
- Dual-SIM selection dialog for outgoing calls
- Localization (e.g. `values-hi/strings.xml`)
- More unit tests for note storage, backup edge cases and profile time-window matching (keep them pure JVM)
- Screenshots for the README

## Security

If you find a security or privacy issue, please report it privately via GitHub's security advisory feature on the repository rather than a public issue.
