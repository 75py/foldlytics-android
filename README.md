# Foldlytics

[日本語](README-ja.md)

How often do you actually unfold your phone?

Foldlytics is an Android app for compatible foldable phones. It shows how much time you spend on the cover and inner displays, how many opens it detects, and which apps you use on each display.

Download: [https://play.google.com/store/apps/details?id=com.nagopy.android.foldlytics](https://play.google.com/store/apps/details?id=com.nagopy.android.foldlytics)

[Why I built Foldlytics and the design choices behind it](docs/CONCEPT.md)

[How Foldlytics measures usage](docs/MEASUREMENT.md)

[Privacy policy](https://www.nagopy.com/privacy-policy/)

## What you can see

- A home-screen widget showing your inner display share and usage summary.
- Cover and inner display time, plus the inner-display ratio.
- Detected open counts.
- Inner-display use for each opening, with median, average, and longest time,
  plus the three longest uses and their top app usage.
- Average detected opens per observed day.
- Days with recorded data and days on which the inner display was used.
- Inner-display ratio and detected-open trends over longer periods.
- A comparison between the first 30 days and the latest 30 days when enough
  history is available.
- App rankings by total display time, cover display, or inner display, limited
  to launchable apps and shown with their icons.
- Per-app cover/inner shares, grouped by the display with the higher share and
  ordered by measured time on that display.
- Data coverage and collection status.
- Daily CSV export for all saved history, to a destination you choose.

Inner-display use treats each detected opening followed by a detected close as
one use. The statistics include known zero-time uses. If any positive-length
part of a use has screen or lock evidence that cannot establish either active or
inactive use, that whole use is left out, even if later evidence is available.
Confirmed screen-off or locked periods count as zero use, and an opening and
closing at the same time can remain a valid zero-time use. For the three longest
uses, the breakdown shows at most three apps or simultaneous-app combinations.
Simultaneous use is grouped by the definitely resumed apps and each interval
is counted once. Entries beyond the three shown, time involving non-launchable
apps, and intervals that cannot be matched to an app are shown as Other.
When exactly one app is definitely resumed, its session time is
attributed even if older activity events leave another app only possibly resumed;
this can approximate genuinely split use when Android's evidence is ambiguous.
The same usage events already stored on the device are used,
with no new permission or automatic data transfer; the derived cache can be
regenerated from the saved source events.

App usage starts with apps sorted by total usage time. You can also sort by time
on the outer or inner display. In the By display view, each app appears under the
display where it was used longer. Each list is sorted by time on that display,
longest first. Apps with equal time on both displays appear in neither list.
Time when the display is unknown is shown separately and excluded from totals
and percentages.

## Home-screen widget

Add Foldlytics from your launcher's widget picker. The donut shows your inner display share
from a 2×2 size, including with larger system text. Widen the widget to also see inner and
cover display time and opens, grouped beside the chart as in the shared image.
Increasing the height keeps these rows together.
Choose a one-day, seven-day, or thirty-day period; seven days is the default.

Values reflect the last successfully collected records. Check the displayed dates and last sync
time. Use Refresh to sync, or tap the widget to open analysis for the corresponding period.
The widget distinguishes unavailable records and required Usage Access from a measured zero.

## Build and test

Use JDK 17 and Android SDK 37.

```shell
./gradlew testDebugUnitTest
./gradlew lintDebug
./gradlew assembleDebug
```

To run the unit tests and build together:

```shell
./gradlew testDebugUnitTest assembleDebug
```

The debug APK is generated at
`app/build/outputs/apk/debug/app-debug.apk` with application ID
`com.nagopy.android.foldlytics.debug`. The production application ID is
`com.nagopy.android.foldlytics`.

`connectedDebugAndroidTest` can reinstall the target app and clear its data.
Do not run it on a device that contains Foldlytics history you want to keep;
use an emulator or a dedicated test device.

## Acceptance tests

`acceptance/` drives the release build on an emulator of a foldable phone with Google Play, the way a
person does: the usage-access guide, the summary on both displays, opening and closing the device with
the uses and apps it records, the app lists, periods and trends, fold detection, CSV and report, sharing,
the home screen widget, the menu, Japanese, and rotation and a change of the language while the app is open. [GitHub Actions](.github/workflows/acceptance.yml) runs all of them for every pull
request and for `main`. The latest results, with a screenshot of each step, are in the
[acceptance-results](https://github.com/75py/foldlytics-android/tree/acceptance-results) branch.

The main tests, marked with `@OldestAndroid`, also run on Android 10, for `main` and when the tests
change ([workflow](.github/workflows/acceptance-oldest.yml),
[results](https://github.com/75py/foldlytics-android/tree/acceptance-results-oldest)).

[CHECKLIST.md](acceptance/CHECKLIST.md) (in Japanese) lists what the app should do and which test
checks it. The results page shows it with the results, and which screens changed since the last
passing run on `main`. A change on a screen does not fail the run.

If you change a screen or a feature, change its test and CHECKLIST.md in the same pull request. Not covered: a real
device, the background sync every six hours, a real age signal response, and the calculation over long
periods, which the unit tests check.

## Tests of an update

`update/` checks what a fresh install cannot show: that nothing is lost when someone who uses the
published version updates the app. It installs the published version, sets it up the way a person does,
installs the new version over it, and looks at the recorded uses, the widget with its period, the usage
access and the saved displays. [GitHub Actions](.github/workflows/update.yml) runs it for every pull
request and for `main`. The results are in the
[acceptance-results-update](https://github.com/75py/foldlytics-android/tree/acceptance-results-update)
branch, and [CHECKLIST.md](update/CHECKLIST.md) (in Japanese) lists what should stay.

Both versions are built from source and signed with **the same test key**. The files that Google Play
delivers, and an update with the real key, are not tested here.

After a new version is published, raise `update-from` in the workflow to its tag. If you save something
new, add it to these tests and to CHECKLIST.md in the same pull request.

## Guardrails

[Guardrails](.github/workflows/guardrails.yml) checks every pull request for things that a review can miss.
It runs once a week as well, because vulnerabilities are also found in libraries that did not change.

| It fails when | What to do |
| --- | --- |
| The permissions, or the screens and services of the release build, differ from [release-manifest.xml](app/release-manifest.xml) | If that is intended, build with `./gradlew :app:assembleRelease`, then run `scripts/check-release-manifest.sh --update` |
| The app contains a library or a version that is not in [gradle.lockfile](app/gradle.lockfile) | If that is intended, run `./gradlew :app:dependencies --configuration releaseRuntimeClasspath --write-locks` |
| A library of the app has a [known vulnerability](https://osv.dev) | Update the library |
| Android lint finds a security problem in the code | Fix the code |
| Gradle itself, or the file that starts it, is not the one that Gradle published | Update Gradle with `./gradlew wrapper --gradle-version <version> --gradle-distribution-sha256-sum <checksum>`, and take the checksum from [the list by Gradle](https://gradle.org/release-checksums/) |
| [zizmor](https://docs.zizmor.sh/audits/) finds a risky setting in GitHub Actions or Dependabot | Fix the setting |
| The name of the branch starts with `claude/break-check-` | Do not merge it. The app is broken on purpose there, to see whether the tests notice |

Commit the updated file with the change that needs it, and say in the pull request why it changed.
The checks do not look at the tools that build the app, such as Gradle plugins.

## Project structure

- `app/src/main/java/com/nagopy/android/foldlytics/`: activity, application,
  and view model.
- `data/`: UsageStats reading, synchronization, Room storage, aggregation, and
  CSV generation.
- `model/`: immutable domain values and period rules.
- `ui/`: Jetpack Compose home, charts, calibration, and diagnostics.
- `app/src/test/`: deterministic JVM tests.
- `app/src/androidTest/`: database and Compose device tests.
- `docs/`: product documentation.
- `metadata/`: Google Play listing texts and images, and release notes.
- `store-assets/google-play/`: sources of the listing images and wording rules.

## Technology

- Kotlin and Jetpack Compose
- Android Gradle Plugin 9.3.0
- `UsageStatsManager.queryEvents()`
- Jetpack WindowManager
- `TYPE_HINGE_ANGLE` diagnostics
- Room
- WorkManager

## No network access

Foldlytics must not have the `INTERNET` permission, so it cannot connect to the network by itself.
Libraries can add the permission without anyone noticing, so the acceptance tests look at the permissions
of the release build and fail when it is there (`forbidden-permissions` in `.github/workflows/acceptance.yml`, done by
[android-acceptance](https://github.com/75py/android-acceptance)). The same check refuses `ACCESS_NETWORK_STATE` and `FOREGROUND_SERVICE`.
CI runs `scripts/check-forbidden-android-permissions.sh` on the debug build too.
Only the separate test apps in `acceptance/` and `update/` have it, to fold the emulator. They are never published.

## Age signal (California)

This app asks Google Play for the user's age range at launch, because California's
[Digital Age Assurance Act](https://california.public.law/codes/civil_code_section_1798.501)
requires every app developer to do so from January 1, 2027. The app behaves the same for all ages:
the answer is discarded, and is never stored or sent. Where Google Play does not report mandatory
sharing, nothing beyond that check is requested, and any failure is ignored.

- **Where:** `AgeSignal.kt`, called once from `MainActivity.kt`, and the
  `com.google.android.play:age-signals` dependency. Nothing else depends on them.
- **Review:** whenever the target SDK is raised, at least once a year. Check the
  [regions](https://developer.android.com/distribute/age-appropriate-experiences/regional-protections)
  and the [library release notes](https://developer.android.com/google/play/age-signals/release-notes).
  Last reviewed: 2026-12-29 (library 0.0.6).
- **Remove:** if the law no longer applies, delete `AgeSignal.kt`, its call, the dependency, and
  this section.

## License

Foldlytics is licensed under the [Apache License 2.0](LICENSE).
