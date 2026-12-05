# TopOff — project briefing for Claude Code

## What this is
An Android app (Kotlin, Jetpack Compose, Material 3, Room) that tracks fuel fill-ups and
answers: cost per mile, cheapest station / day, efficiency trend. Differentiator: **zero typing,
one tap** — fill-ups are detected automatically from connected-car data (Smartcar: fuel %, odometer,
GPS); the user only taps the price.

Owner: Tanusha Srinivasalu (beginner Android dev, strong in SQL/data). Portfolio project for
data/analyst job interviews; also headed to the Play Store. Explain changes in plain words.

## Layout
- `app/src/main/java/com/tanusha/topoff/`
  - `model/` — `FillUp` (one pump visit), `Insights` + `InsightsCalculator` (all the math)
  - `data/db/` — Room: `FillUpEntity`, `FillUpDao`, `TopOffDatabase` (version 1, destructive migration OK while in dev)
  - `data/FillUpRepository.kt`, `data/SampleData.kt`, `data/SettingsStore.kt` (tank size, auto-sync switch, notification-asked flag; survives disconnect)
  - `data/smartcar/` — `SmartcarClient` (plain HttpURLConnection), `TokenStore` (SharedPreferences, login only; wiped on disconnect), `FillUpDetector` (fuel-% jump ≥ 15 pts = fill-up), `SyncUseCase` (one sync; shared by "Sync now" and the worker, guarded by a Mutex), `SyncWorker` + `SyncScheduler` (unique periodic work "car-sync", 15 min, needs network), `FillUpNotifier` (channel `fill_ups`; tap opens the price dialog via extra `fillUpId`)
  - `ui/home/` — `HomeScreen`, `HomeViewModel` (`CarState`), `MyCarCard` (asks POST_NOTIFICATIONS once after connect on Android 13+)
  - `ui/settings/SettingsScreen.kt` — tank size, "Sync every 15 min", Disconnect (gear icon in home header)
  - `ui/car/CarDashboardScreen.kt` — Android Automotive OS view, shown instead of the phone UI when `FEATURE_AUTOMOTIVE` is present (`CarApp` in MainActivity). Two landscape columns reusing `StatsGrid`, `SpendingCard`, `PriceDialog`, `MyCarCard(showDisconnect = false)`; everything drawn 1.35× via `LocalDensity`. No add form, no settings.
  - `ui/add/AddFillUpScreen.kt`, `ui/components/` (FuelGauge, BarChart, LineChart), `ui/theme/`
- Navigation is a simple `enum Screen` in `MainActivity` (no nav library yet).

## Conventions
- Package `com.tanusha.topoff`. Min SDK 26, compile/target 37, AGP 9 with built-in Kotlin, KSP for Room.
- `gradle.properties` has `android.disallowKotlinSourceSets=false` (needed for KSP + AGP 9). Keep it.
- Secrets live only in `local.properties` (`SMARTCAR_APPLICATION_ID`, `SMARTCAR_CLIENT_ID`, `SMARTCAR_CLIENT_SECRET`) → `BuildConfig`. Never commit them, never print them.
- Smartcar (2026 model): Connect URL takes `application_id` (UUID) with `response_type=none` and redirects back with `user_id`. The app then gets an application access token via client-credentials at `https://iam.smartcar.com/oauth2/token` (`client_id`/`client_secret` = `client_…` values from API credentials tab; token lasts 1 h, no refresh) and calls API v3 at `vehicle.api.smartcar.com/v3` (`/connections?filter[userId]=…&filter[vehicle.mode]=simulated` → vehicle id; `/vehicles/{id}/signals` → codes `internalcombustionengine-fuellevel`, `internalcombustionengine-range`, `odometer-traveleddistance`, `location-preciselocation`; distances in km → convert to miles) with `Authorization: Bearer` + `sc-user-id`. Before Play Store: move the token call to a small backend (secret must not ship in the APK). Redirect URI: `sc<APPLICATION_ID>://exchange` (manifest placeholder `smartcarScheme`). Mode is `simulated` for now.
- Prefer no new third-party libraries unless clearly needed; draw charts with Canvas.
- Money math: price-less (auto-detected) fill-ups count as $0 until the user sets a price.
- Commit messages: short imperative summary, then a blank line, then why.

## Roadmap
1. ✅ Phone app basics (Room, add screen)
2. ✅ Insights + charts (weekly/monthly spend, MPG trend, swipe-to-delete)
3. 🟡 Automatic tracking — 3a connect + manual "Sync now" ✅; 3b background sync (WorkManager, 15 min) + fill-up notification + settings screen ✅. Still open: backend for the token call, real station names via Places, encrypt tokens
4. ✅ Android Automotive OS dashboard (emulator `TopOff_Car`)
5. 🟡 Play Store — prep ✅ (adaptive + themed icon, 1.0.0, signed AAB, `docs/PRIVACY.md`, `docs/play-listing.md`, demo video `docs/media/topoff-demo.mp4`). Still open: token backend (blocks upload), 512px store icon, Play-sized screenshots, closed test (12 testers × 14 days), LinkedIn posts
6. Two documents: professional (interview) + plain-words explainer

## Car emulator (AAOS)
- AVD `TopOff_Car`: `system-images;android-35-ext15;android-automotive;x86_64`, device `automotive_1080p_landscape` (1080×600 @ 120 dpi). API 36.1 automotive exists only on the canary channel.
- `cmdline-tools/latest` is installed. `sdkmanager` now forwards to the `android` CLI; use `android.exe --no-metrics sdk install "system-images/..."` (slashes; `;` breaks through `.bat` files).
- The car has two displays, so screenshots need one: `adb -s emulator-5556 exec-out screencap -p -d <id>` (ids from `dumpsys SurfaceFlinger --display-id`; main screen is `EMU_display_0`).
- Screenshots live in `docs/screenshots/` (README uses them).

## Release & media
- Icon: `drawable/ic_launcher_background.xml` (navy), `ic_launcher_foreground.xml` (amber drop + nozzle, scaled 0.82 to stay in the safe zone), `ic_launcher_monochrome.xml` (themed icon). No PNG mipmaps.
- Signing: upload key at `C:\Users\stanu\topoff-upload.jks`, passwords in git-ignored `keystore.properties` (project root). Never commit or print either. `.\gradlew.bat bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`.
- Release uses `optimization { enable = true }`. Don't add `packageScope`: it made the release crash at startup (IllegalAccessError in kotlin.collections).
- Demo video: `adb shell screenrecord` on the phone emulator works, but the browser can't seek through it while its pane is hidden; check frames by decoding (WebCodecs) or by frame sizes. Git Bash needs `MSYS_NO_PATHCONV=1` for `/sdcard/...` paths. Give the app ~5 s to start before scripted swipes.

## Build & run
Open in Android Studio, Sync, Run on the "Medium Phone API 37" emulator. From a shell:
`.\gradlew.bat assembleDebug` (Windows). Tests: `.\gradlew.bat testDebugUnitTest`.
