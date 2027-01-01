# Foldlytics

An Android app that shows how long a foldable phone is used on each display. README.md describes the features, the structure and the tests, and `docs/MEASUREMENT.md` how usage is measured. This file holds what is easy to get wrong.

## Rules

- **No `INTERNET` permission in the published app.** This matters most, because libraries can add it without anyone noticing. CI also refuses `ACCESS_NETWORK_STATE` and `FOREGROUND_SERVICE`. Only the test app in `acceptance/` has network access. If a library needs it, do without the library.
- **Usage data stays on the device.** Add no telemetry, no new exported component and no wider permission unless 75py asked for it. Never commit usage data or reports from a real device.
- **A change to a screen or a feature includes its acceptance test and its row in `acceptance/CHECKLIST.md`** (in Japanese). CI checks that both name the same tests.
- **A change to logic includes a unit test** that fails without the change. There is no coverage target, so do not add tests that only repeat the code.
- **The age signal changes nothing in the app.** The answer is thrown away. Do not store, send, show or branch on it. README has the reason and the place.
- **Raising `versionCode` includes release notes** in `metadata/ja-JP/changelogs/<versionCode>.txt` and `metadata/en-US/changelogs/<versionCode>.txt`, up to 500 characters each. List only what users notice, compared with the version now on Google Play, as plain `・` (Japanese) and `•` (English) bullets.
- **Screens follow Material Design** and stay simple.
- **Texts that users read are short and plain**, in Japanese and English: name the feature, then stop. No slogans, and no explanation of what the screen already shows.
- **Releases are made outside this repository.** Do not create tags or GitHub Releases, and do not add signing keys or publishing steps.
- **GitHub Actions are pinned to a commit hash**, with the version in a comment. Keep that for new ones.
- **This repository is public.** Call the maintainer 75py. Leave out other personal names, email addresses, and the names and contents of private repositories, also in commits and pull requests.

## Good to know

- Put event processing in `data/`, immutable values in `model/`, and state changes in the view model. Composables get values and callbacks.
- Daily summaries are cached. When the rules of the aggregation change, raise `AGGREGATION_VERSION`, or old days keep the old numbers.
- When the database changes, raise its version, add a migration and commit the new schema in `app/schemas/`. People have months of history that Android itself no longer has.
- `connectedDebugAndroidTest` can delete the data of the app. Use an emulator, never a phone with real history.
- `store-assets/google-play/README.md` describes the store page and how its pictures are made.
- README.md, `docs/CONCEPT.md` and `docs/MEASUREMENT.md` each have a Japanese version (`-ja`). Change both.

## Check your work

JDK 17 and Android SDK 36.

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Run what fits the change. A change to documents alone needs no Gradle run. The acceptance tests need an emulator and run in CI for every pull request, so let CI run them, then read its result. When a test fails, fix the cause. Do not skip, loosen or delete the test to get green. A change to aggregation, time boundaries, calibration or posture needs a deterministic unit test.

## Commits and pull requests

- Commit subjects are short English imperatives. Titles and bodies of pull requests are in Japanese, and so are replies to 75py.
- In the body, say what changes for users, what you checked and how, and what nobody has checked yet, such as a real device. For a changed screen, add pictures from before and after.
- Finish the work up to a pull request that is ready to read, without asking about steps that can be undone. Merging, releasing and replying to other people's issues are up to 75py.

## Code Review Rules

- **Data that leaves the device.** Flag a change that can give the published app the `INTERNET` permission or send usage data elsewhere: the manifest, a manifest merge rule, a new or updated library, an exported component, or a weaker permission check in CI. Sharing and exporting that the user starts is fine, and `acceptance/` may have network access.
- **Lost or wrong history.** Flag a database change without a migration, a change to the aggregation without a new `AGGREGATION_VERSION`, and time that is counted twice or while the screen is off or locked.
- **Tests that stop testing.** Flag a changed behavior without a change in `acceptance/`, and an assertion or a wait that was loosened so that a broken app would pass. Changes that users cannot notice need no new acceptance test.
