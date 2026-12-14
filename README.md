# SyncTrip for Android

An Android version of the SyncTrip prototype, written in Kotlin with Jetpack Compose.
It talks to the same SyncTrip backend (`/api/v1/trips`) as the iOS app.

## Screens

| Figma | Screen | Data |
| --- | --- | --- |
| 01 | Trips | Real trips from the backend, grouped into Now / Upcoming / Past |
| 02 | Day plan | Real activities for the selected trip, free slots, now line |
| 03 / 07 | Add and edit activity | Saves to the backend |
| 04 | Suggestions | Fixed list of general ideas |
| 05 | Review & save | Save and send (pending) or save right away |
| 06 | Activity details | Real activity; Open in Maps uses the phone's maps app |
| 08 / 09 | Saved toast, pending approval alert | After Review & save |
| 23 / 24 | Votes | Sample data only |

Map and Settings in the menu bar are inactive, as on iOS. Forks, members and chat are static.

## Run it

1. Install [Android Studio](https://developer.android.com/studio) and open this folder.
   Android Studio downloads Gradle 8.11.1 and the Android SDK on first sync.
2. Start the backend on this computer (from the SyncTrip repo):
   `python -m uvicorn backend.main:app --reload`
3. Run the `app` configuration on an emulator. The emulator reaches this computer at
   `10.0.2.2`, so the default API address is `http://10.0.2.2:8000`.

To use another backend or starting trip, add these to `~/.gradle/gradle.properties`
(or pass them with `-P`):

```
synctrip.apiUrl=http://10.0.2.2:8000
synctrip.tripId=trip001
```

Plain HTTP is only allowed for `10.0.2.2`, `localhost` and `127.0.0.1`
([network_security_config.xml](app/src/main/res/xml/network_security_config.xml)).
Use HTTPS for anything else.

## Tests

`app/src/test` has unit tests for the models (dates, trip sections, timeline, suggestions,
votes, JSON shape) and the API client (against a mock server). Run them from Android Studio,
or with `gradle testDebugUnitTest`. GitHub Actions runs the tests and builds a debug APK on
every push ([build.yml](.github/workflows/build.yml)).

To get a `gradlew` script, run `gradle wrapper` once (Android Studio's terminal works).

## Layout

```
app/src/main/java/app/synctrip/
  model/   Activity, Trip, Vote, Suggestion, Page, Timeline, TimeText
  data/    ActivityApi (OkHttp + kotlinx.serialization), TripStore, TripListStore
  ui/      Root (navigation), MenuBar, theme, components, and one folder per screen
```
