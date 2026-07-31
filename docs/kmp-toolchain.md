# Kotlin Multiplatform toolchain — restructure notes

Compiled: 2026-07-31, during the Android-only → KMP (Android + iOS) restructure (commit `3033695`).
Records *why* the toolchain looks the way it does and every non-obvious failure hit getting there —
save re-deriving this from scratch on the next version bump.

## Version pins (as resolved 2026-07-31 — re-verify before trusting on a later date)

| Component | Version | Why this one, not latest/other |
|---|---|---|
| AGP | 9.2.0 | Latest stable at the time (April 2026 release). Forces the module split below — not optional past AGP 9.0. |
| Kotlin | 2.3.20 | **Not** 2.4.0 (latest stable) — KSP's Kotlin 2.4.0 support is an open, unresolved GitHub issue (google/ksp#2965) with a known Gradle-plugin build failure. 2.3.20 avoids it. Re-check #2965 before bumping. |
| KSP | 2.3.10 | Decoupled from Kotlin version as of KSP 2.3.0+ (no longer `<kotlin>-<ksp>` format) |
| Compose Multiplatform plugin | 1.11.1 | Latest **stable** (1.12.0 was beta-only at compile time). Min Kotlin 2.1.0, recommended 2.2.20+ for iOS — 2.3.20 clears both. |
| Room | 2.8.4 | Latest stable, KMP-capable since 2.7.0 |
| DataStore | 1.2.1 | Latest stable. Only the **Preferences** flavor is KMP — Proto DataStore is Android/JVM-only. |
| Lifecycle (ViewModel) | 2.11.0 | Latest stable, full KMP target support since 2.8.0 |
| kotlinx-coroutines-core | 1.11.0 | Had to pin explicitly (see Dispatchers.IO bug below) — don't rely on transitive resolution |
| Gradle wrapper | 9.6.1 (unchanged) | AGP 9.2.0 needs Gradle ≥ 9.4.1 — already satisfied, no wrapper bump needed |
| compileSdk | **37** | Bumped from 36 — `androidx.lifecycle:2.11.0`'s AAR metadata requires compileSdk ≥ 37. `targetSdk` stays 36 (already satisfies Play's post-2026-08-31 requirement); compileSdk and targetSdk are independent knobs, bumping one doesn't force the other. |
| minSdk | 26 | 96.1% device reach (April 2026 Statcounter via apilevels.com) vs 96.6% at minSdk 24 — 0.5% cost buys adaptive icons + modern background/notification behavior |

## Forced module split (AGP 9.0+ breaking change)

**`com.android.application` + `org.jetbrains.kotlin.multiplatform` in the same Gradle module is
banned as of AGP 9.0.** Not a style choice — the build fails outright with:

```
Failed to apply plugin 'com.android.internal.application'.
The 'com.android.library' (or 'com.android.application') plugin is not compatible with the
'org.jetbrains.kotlin.multiplatform' plugin since AGP 9.0.
```

Official fix (from kotlinlang.org/docs/multiplatform/multiplatform-project-agp-9-migration.html):
split into two modules.

```
composeApp/   KMP library. Plugins: kotlin(multiplatform) + com.android.kotlin.multiplatform.library
              (NOT com.android.library). Uses kotlin { androidLibrary { ... } } block, not the old
              androidTarget() + android { } combo.
androidApp/   Plain com.android.application module. Plugins: androidApplication + composeMultiplatform
              + composeCompiler. NO kotlin.android plugin needed — AGP 9's built-in Kotlin support
              compiles it automatically. Holds only MainActivity + manifest + res.
```

`androidApp` depends on `composeApp` via `implementation(project(":composeApp"))`.

## Gotchas hit, in the order they broke the build

1. **Root `build.gradle.kts` plugin declaration must exist for every plugin id used anywhere**,
   even the new `com.android.kotlin.multiplatform.library` one — forgetting it gives a cryptic
   `"already on the classpath with an unknown version"` error that looks like a version conflict
   but is actually a missing `apply false` declaration.

2. **`iosX64` (Intel simulator) target no longer exists** in Compose Multiplatform 1.11.1 —
   `compose-runtime`/`foundation`/`ui` publish no iosX64 variant at all. This is ahead of Kotlin's
   own general x86_64-Apple deprecation (planned Sept 2026) — Compose MP already dropped it. Only
   `iosArm64` + `iosSimulatorArm64` are valid targets now.

3. **`androidx.lifecycle:2.11.0` requires compileSdk 37**, checked via AAR metadata at build time
   (`checkDebugAarMetadata` task) — not a compile error, a metadata-check failure with a clear
   message pointing at the exact dependency and required SDK level.

4. **`composeApp`'s `commonMain` dependencies must be `api`, not `implementation`**, for anything
   `androidApp` calls directly (compose runtime/ui, `lifecycle-viewmodel-compose`'s `viewModel()`
   function). Gradle's `implementation` visibility doesn't leak past a library module boundary —
   `androidApp` got `Unresolved reference` on `viewModel(...)` until this was fixed. Obvious in
   hindsight, easy to miss because single-module Android projects never hit this.

5. **`Dispatchers.IO` fails to resolve on Kotlin/Native targets** with
   `Cannot access 'val IO': it is internal in 'kotlinx.coroutines.Dispatchers'` — a real upstream
   kotlinx.coroutines bug (github.com/Kotlin/kotlinx.coroutines issues #3923 and #4568). The Native
   actual declares `public actual val Dispatchers.IO` as an extension property with
   `@Suppress("EXTENSION_SHADOWED_BY_MEMBER")`, because the same object also has an *internal*
   member also named `IO` — and Kotlin's member-vs-extension resolution prefers the member,
   inaccessible or not. **Fix: add `import kotlinx.coroutines.IO` explicitly** alongside
   `import kotlinx.coroutines.Dispatchers` — forces resolution to the public extension. IDE
   "optimize imports" will happily strip this import back out since it looks redundant; if the iOS
   build starts failing on this again, check for that first.

6. **Room's `BundledSQLiteDriver` is pure Kotlin/Native — no cinterop, no CocoaPods** — this is
   *why* `iosArm64`/`iosSimulatorArm64` compile cleanly on Linux with no Xcode. The alternative,
   `NativeSQLiteDriver` (wraps the OS-provided SQLite), needs a `-lsqlite3` linker flag and would
   still work without cinterop/CocoaPods, but wasn't needed here — bundled driver was simpler and
   sufficient.

7. **iOS compiles on Linux — genuinely verified, not assumed.** Kotlin/Native cross-compiles klibs
   for Apple targets on any host as long as there's no cinterop/CocoaPods dependency in the graph.
   `./gradlew :composeApp:compileKotlinIosArm64` and `:compileKotlinIosSimulatorArm64` both pass on
   this machine (Arch Linux, no Mac). Actually *linking a runnable `.app` / running the simulator*
   still requires macOS — that part was not attempted, `iosApp/` Xcode project deliberately not
   created yet.

## Verification performed (all passed)

- `./gradlew :androidApp:assembleDebug` / `:assembleRelease` — both build
- `./gradlew :composeApp:compileKotlinIosArm64` / `:compileKotlinIosSimulatorArm64` — both compile,
  on Linux, no Mac
- On-device (Android emulator `medium_phone`, API level matching this SDK install): incremented Row
  counter to 3, Repeat to 2 → `adb shell am force-stop` → relaunched → **values persisted** (Room
  read back 3 and 2 correctly). Confirms the `remember{}` → Room migration actually works, not just
  compiles.

## Expect/actual pattern used for platform-specific Room setup

Android needs a `Context` to build the database; iOS needs `NSHomeDirectory()`. Since
`expect`/`actual` requires identical signatures across platforms, a zero-arg
`expect fun getDatabaseBuilder()` can't carry the Android `Context` — solved with an `expect class`
whose *constructor* differs per platform instead of a top-level function:

```kotlin
// commonMain
expect class DatabaseBuilderFactory {
    fun create(): RoomDatabase.Builder<AppDatabase>
}

// androidMain
actual class DatabaseBuilderFactory(private val context: Context) {
    actual fun create(): RoomDatabase.Builder<AppDatabase> { ... }
}

// iosMain — no constructor params needed
actual class DatabaseBuilderFactory {
    actual fun create(): RoomDatabase.Builder<AppDatabase> { ... }  // uses NSFileManager
}
```

This is the pattern androidx's own Room-KMP guide uses (developer.android.com/kotlin/multiplatform/room) —
not something invented here, just the correct answer to "how do differing constructor needs work
with expect/actual."
