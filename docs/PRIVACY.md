# TopOff privacy policy

_Last updated: December 4, 2026_

TopOff is a fuel tracker that runs on your phone (and on Android Automotive OS car screens). This page explains, in plain words, what it stores and where that data goes.

## The short version
- Your fill-ups stay **on your device**. TopOff has no server and no account of its own.
- **No ads, no analytics, no tracking, no selling of data.** The app contains no advertising or analytics code.
- If you connect a car, TopOff reads a few values from it through **Smartcar**, a third-party connected-car service, and only while you stay connected.

## What TopOff stores on your device
| Data | Why |
|---|---|
| Fill-ups: date, station name, gallons, price per gallon, odometer, full-tank flag | To calculate cost per mile, MPG and spending |
| Settings: tank size, "sync every 15 min" on/off, whether we've asked for notification permission | To remember your choices |
| Smartcar connection: your Smartcar user ID, vehicle ID, a short-lived access token, and the last fuel level, odometer and sync time we saw | To read your car and spot a new fill-up |

All of this is kept in the app's private storage. Uninstalling TopOff deletes it. Swiping a fill-up away deletes that fill-up. **Disconnect** (in Settings) deletes the Smartcar connection data.

**Android backup:** like most apps, TopOff allows Android's built-in backup. If backup is turned on for your Google account, Android may include TopOff's data in that backup. TopOff itself doesn't send it anywhere.

## Connecting a car (optional)
When you tap **Connect your car**, Smartcar's own page opens in your browser. You sign in to your car brand there; TopOff never sees that password. TopOff asks Smartcar for permission to read:
- vehicle info (make, model, year)
- fuel level and range
- odometer
- location

TopOff reads these values from Smartcar when you tap **Sync now**, and about every 15 minutes in the background if that setting is on. Smartcar handles this data under its own privacy policy: <https://smartcar.com/privacy>.

**About location:** the car's location is used for one thing: turning the spot where you filled up into a rough place name (for example "Gas near Main St, Springfield"). TopOff uses Android's built-in address lookup for this, which may send the coordinates to Google's location service. TopOff saves only the place name, not the coordinates.

## Permissions
| Permission | Why |
|---|---|
| Internet | Talk to Smartcar to read your car |
| Notifications (Android 13+) | Show "Fill-up detected, tap to set the price" |
| Network state | Only run the background check when you're online |
| Wake lock, run at startup, foreground service | Added by Android's WorkManager so the 15-minute background check keeps running reliably, including after a restart |

TopOff doesn't ask for your phone's own location, contacts, camera, microphone or files.

## Children
TopOff isn't directed at children under 13.

## Changes and contact
If this policy changes, the new version will be posted here with a new date.
Questions: open an issue at <https://github.com/tanusha07/topoff/issues>.
