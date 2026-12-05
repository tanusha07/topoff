# TopOff ⛽

**Zero typing, one tap.** An Android app that notices your fill-ups for you and tells you what each mile actually costs.

Most fuel-tracking apps make you type the miles, gallons and price after every fill-up, so people stop using them within a week. TopOff reads connected-car data instead:

- **Fuel level jumps** (20 % → 95 %) → a fill-up happened
- **Odometer** → miles driven since the last fill-up
- **GPS at that moment** → which gas station it was
- **Price** → the one thing a car can't know. TopOff shows that station's current prices and you tap one.

## What it answers
- How much does each mile actually cost me?
- Which gas station or day of the week is cheapest?
- Is my car getting less efficient over time?

Weekly and monthly charts, small playful animations, and a clear overall report.

## Screenshots

| Phone | In the car (Android Automotive OS) |
|---|---|
| <img src="docs/screenshots/phone-home.png" width="260" alt="TopOff home screen on a phone"> | <img src="docs/screenshots/car-dashboard.png" width="520" alt="TopOff dashboard on a car screen"> |

🎬 **Demo video (24 s):** [docs/media/topoff-demo.mp4](docs/media/topoff-demo.mp4): open the app, the gauge counts up, scroll, switch Weekly/Monthly, tap Sync now.

## Download
📱 **Google Play:** coming soon (closed test first). The link will go here.

Privacy policy: [docs/PRIVACY.md](docs/PRIVACY.md)

## Tech
- Kotlin · Jetpack Compose · Material 3
- Room (SQLite) for local storage
- Smartcar API for connected-car data (fuel level, odometer, location)
- Android Automotive OS: the same app shows a landscape, glanceable dashboard on a car's built-in screen

## Status
🚧 In progress — started Nov 30, 2026.

- ✅ Phase 1 — fill-up log with local database
- ✅ Phase 2 — cost per mile, MPG trend, weekly/monthly spending charts, cheapest station & day
- 🟡 Phase 3 — connected-car sync via Smartcar (simulated mode): connect, read fuel/odometer/location, auto-detect fill-ups, background check every 15 min with a "Fill-up detected — tap to set the price" notification, settings (tank size, sync on/off, disconnect). Next: a small backend for Smartcar tokens and real station names
- ✅ Phase 4 — Android Automotive OS dashboard: big cost-per-mile gauge, car status, stat tiles and monthly spending; only Sync now and Set price (no typing in the car)
- 🟡 Phase 5 — Play Store release: app icon (with themed icon), version 1.0.0, signed release bundle, privacy policy and store listing ready. Next: move the Smartcar token call to a backend, then a closed test

## Run it yourself
1. Clone, open in Android Studio.
2. (Optional, for car sync) create a free app at [dashboard.smartcar.com](https://dashboard.smartcar.com), add redirect URI `sc<APPLICATION_ID>://exchange`, and put `SMARTCAR_APPLICATION_ID`, `SMARTCAR_CLIENT_ID` and `SMARTCAR_CLIENT_SECRET` in `local.properties`.
3. Run on an emulator (API 26+).

## Author
Tanusha Srinivasalu · [LinkedIn](https://www.linkedin.com/in/tanusha-srinivasalu-37b3491aa/) · [GitHub](https://github.com/tanusha07)
