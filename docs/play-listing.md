# Google Play listing: TopOff

## Title (max 30 characters)
```
TopOff: Fuel Cost per Mile
```
26 characters.

## Short description (max 80 characters)
```
See what each mile really costs: fill-ups, MPG and cheapest station, one tap.
```
77 characters.

## Full description (max 4,000 characters)
```
TopOff answers one question: what does each mile you drive actually cost?

Log your fill-ups and TopOff works out the rest:
• Cost per mile, shown on a big animated gauge
• Miles per gallon, and whether your car is getting more or less efficient over time
• How much you spent this month, with weekly and monthly charts
• The cheapest station you use, and the cheapest day of the week to fill up

Adding a fill-up takes a few seconds: station, gallons, price and odometer. Swipe a fill-up left to delete it.

AUTOMATIC FILL-UPS (CONNECTED CARS, IN TESTING)
TopOff can connect to a car through Smartcar, a connected-car service. When the fuel level jumps, TopOff records the fill-up by itself (gallons from your tank size, odometer and a rough place name) and sends a notification. You only tap in the price.
Right now this works with Smartcar's simulated test vehicles only. It's there so testers can try the feature. Connecting a real car will come in a later version.

ON YOUR CAR'S SCREEN
On cars with Android Automotive OS, TopOff shows a large, easy-to-read dashboard: cost per mile, your car's tank, and your spending at a glance. No typing in the car.

PRIVATE BY DESIGN
• Your fill-ups stay on your device. There's no TopOff account and no TopOff server.
• No ads, no analytics, no tracking.
• Car data is read only when you connect a car, and only the values TopOff needs: fuel level, odometer, location (to name the station) and vehicle info.

TopOff is a personal project by an independent developer. Feedback is welcome on GitHub.
```

## Category and tags (suggested)
- Category: **Auto & Vehicles**
- Contains ads: **No**. In-app purchases: **No**.
- Privacy policy URL: publish `docs/PRIVACY.md` (for example with GitHub Pages) and paste the link.

## Data safety form (draft answers, check before submitting)
- Data collected and **shared with third parties**: none by TopOff itself. Car data comes *from* Smartcar when the user connects a car.
- Data **stored on device only**: fill-up history, app settings, Smartcar connection details.
- Approximate location: the car's location is turned into a place name via Android's address lookup (may contact Google's location service). Only the place name is stored.
- Encryption in transit: yes (HTTPS to Smartcar).
- Users can delete data: yes (swipe to delete, Disconnect, uninstall).

## Graphics you need to upload
| Asset | Requirement |
|---|---|
| App icon | 512 × 512 px, 32-bit PNG (with transparency allowed), max 1 MB |
| Feature graphic | 1024 × 500 px, JPEG or 24-bit PNG (no transparency) |
| Phone screenshots | 2 to 8; JPEG or 24-bit PNG (no transparency); each side 320 to 3,840 px; the long side at most twice the short side. For the best placement: at least 4 screenshots, at least 1,080 px on each side |
| Tablet screenshots (optional) | 7-inch and 10-inch, same format rules |
| Android Automotive OS screenshots | Required only if you publish to cars; landscape. Check Play Console's current Automotive requirements |

Notes on the files in this repo:
- `docs/screenshots/phone-home.png` is 1080 × 2400 with transparency. Play needs it **without transparency** and **no taller than 2,160 px** (twice the 1,080 width). Crop or re-capture before uploading.
- The app icon for the store is not in the repo yet; export it at 512 × 512 from Android Studio (*Image Asset* preview) or a design tool.
- Publishing to **cars** on Google Play is limited to certain app types (media, navigation, messaging and a few others). A fuel tracker may not qualify yet; the car view can stay a demo while the phone app ships.

## Before the first upload
- **Move the Smartcar token call to a small backend.** Right now the Smartcar client secret is built into the app (`BuildConfig`), and anyone can pull it out of a downloaded APK. Fix this before testers outside your own devices get the app.
- Closed test: 12 or more testers for 14 days (needed for new personal developer accounts).
