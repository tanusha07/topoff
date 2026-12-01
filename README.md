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

## Tech
- Kotlin · Jetpack Compose · Material 3
- Room (SQLite) for local storage
- Smartcar API for connected-car data (fuel level, odometer, location)
- Android Automotive OS emulator demo for the in-car dashboard view

## Status
🚧 In progress — started Nov 30, 2026. See the project board / commits for progress.

## Author
Tanusha Srinivasalu · [LinkedIn](https://www.linkedin.com/in/tanusha-srinivasalu-37b3491aa/) · [GitHub](https://github.com/tanusha07)
