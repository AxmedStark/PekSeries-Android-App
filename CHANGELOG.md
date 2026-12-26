# Changelog

All notable changes to the PekSeries project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.11.63] - 2026-12-26
### Fixed
- **Test of the Push Job Alert:** The setup script sent its only test two minutes after creating the alert, which was too early, so no email came. It now repeats the test for 15 minutes. Only one email is sent.

## [1.11.62] - 2026-12-26
### Changed
- **Newer Compose:** Compose 2026.12.00 with Material 3 1.5.0, built with Android SDK 37.1, which this Compose needs. The app still runs on Android 8 and up.

## [1.11.61] - 2026-12-26
### Added
- **Email When the Push Job Breaks:** Google sends an email when episodes could not be announced, or when the push job has not finished a run for almost two hours. On 24 December every notification failed for a few hours, and only the log showed it. The alerts start after `setup-push-alert.sh` has run once in Google Cloud Shell.

## [1.11.60] - 2026-12-26
### Fixed
- **Notifications Lost while TVMaze Is Down:** The push job runs once an hour, and when TVMaze did not answer, the episodes of that hour were never announced. Google now repeats a failed run up to five times within the hour. A missing part of the schedule counts as failed too for the first minutes; before, it was skipped without a word.
- **One Slow Notification Holding Up the Rest:** The push job sends the notifications of an hour at the same time instead of one after another.

## [1.11.59] - 2026-12-26
### Fixed
- **Frozen Builds:** A Gradle build no longer hangs forever at 0% CPU when two modules start Hilt's code generator at the same moment. Since the KSP update in 1.11.16 all modules shared one copy of it, and that copy can lock itself up while it loads. Every module has its own copy again, which makes a clean build a few seconds slower.

## [1.11.58] - 2026-12-26
### Removed
- **Push Switch on Profile:** Notifications are what the app is for, so they are always on from the first sign-in. Someone who had turned them off gets them again; Android's own settings can still turn them off.

### Added
- **Warning about Blocked Notifications:** Home and Notifications show a card when Android blocks the notifications or restricts the app's battery use. A tap opens the right settings. Before, they just stopped arriving.
- **Daily Check:** Shows that were added on another phone also get their notifications on this one, even if the app stays closed here.

### Fixed
- **Notifications That Never Started:** Turning on the notifications of all shows after a sign-in, a new install or a new push token is repeated until it works. Before, it was tried once per app start, and without internet a new phone took its empty list for the real one.

## [1.11.57] - 2026-12-26
### Fixed
- **Adding a Show and Leaving Its Page:** Tapping Add or Remove and leaving the page right away no longer stops halfway. The show was sometimes not saved, or was saved without notifications until the next app start.
- **Show Already Added on Another Phone:** Tapping Add before the page is up to date no longer risks removing a show that was just added on another phone.

## [1.11.56] - 2026-12-26
### Fixed
- **Notification History after Log Out:** The history belongs to its account. It is hidden after logging out and comes back when the same account signs in again; another account on the phone has its own. Since 1.11.55, logging out deleted it. Deleting the account still deletes its history.
- **Notifications while Logged Out:** A notification that was already on its way when someone logged out is not shown any more.
- **Another Account in Delete Account:** Choosing another Google account by mistake no longer creates a new user in Firebase. The app compares the accounts before it asks Firebase.

## [1.11.55] - 2026-12-26
### Added
- **Delete Account:** Profile has a "Delete account" button under Log Out. After a confirmation and choosing the Google account again, it deletes the subscriptions and the account, and clears the name, photo, settings and notification list on the phone.

### Fixed
- **Notifications after Log Out:** Logging out ends the notifications of the account on this phone and clears its notification list. Before, both stayed for whoever used the phone next.

## [1.11.54] - 2026-12-26
### Added
- **Airing Time in Notifications:** A new episode notification ends with the time it airs, on the clock of the phone, such as "S1 E1 - Pilot - 12:00". The small time below it is still when the notification arrived.

### Fixed
- **Made-up Airing Times:** TVMaze has no time for about half of the streaming episodes and fills in noon. The Watchlist showed that noon as the airing time. It now shows only the day for these episodes.
- **Upcoming on Older Phones:** The Watchlist could not read the airing times on older Android versions, so "Upcoming" showed an error there.

## [1.11.53] - 2026-12-25
### Fixed
- **Search after a Change:** The mark on a result appears or disappears by itself when the show is added or removed on its details screen. Before, it stayed old for someone who came back within five seconds.

## [1.11.52] - 2026-12-25
### Fixed
- **Home after a Change:** The mark on a card appears or disappears by itself when the show is added or removed on its details screen. Before, Home had to be pulled down first.
- **Statistics after a Change:** The numbers on Profile follow such a change too. Before, they stayed old until the app was restarted.

## [1.11.51] - 2026-12-25
### Fixed
- **Watchlist after a Change:** A show added or removed on its details screen appears in the Watchlist or disappears from it by itself. Before, the Watchlist had to be pulled down first.

## [1.11.50] - 2026-12-25
### Fixed
- **Category after a Filter:** Choosing "Popular" or another category takes the filters away. Before, the filter icon stayed yellow and the old filters stayed in the sheet, although the list was not filtered any more.
- **Home after Opening a Show:** The chosen category and filters are still marked when you come back. Before, "Airing Now" was marked above any list.

## [1.11.49] - 2026-12-25
### Changed
- **Texts:** All texts of the app are in resource files instead of the code, so the app can be translated later. The wording is the same.

### Fixed
- **Shows without a Date:** A show without a premiere date no longer says "TMDB", "TV Show" or an empty "Premiere:" in the lists.

## [1.11.48] - 2026-12-25
### Changed
- **Profile, Notifications and Sign-in on the Shared Parts:** They use the shared cards, buttons, colors and text sizes. Every screen of the app does now.
- **Push Notifications Setting:** A tap anywhere on the card changes it, not only on the switch.
- **Retry:** The button looks like the other outlined buttons.

### Fixed
- **Profile Photo:** The camera sign on it is no longer cut off.
- **Profile Title:** It stands as high as the titles of the other tabs.
- **Long Names:** A long name no longer pushes the edit button off the screen. If the name of the Google account is longer than 30 letters, it can be edited.
- **Notifications:** "No notifications yet" no longer shows for a moment before the list.
- **Screen Readers:** The buttons on the notifications screen have a name, and the push notifications setting is read together with its state.

## [1.11.47] - 2026-12-25
### Changed
- **Details on the Shared Parts:** The details screen uses the shared buttons, poster and text sizes. The rating is in the yellow of the app.

### Fixed
- **Poster on Full Screen:** A tap on it no longer presses the button behind it, which could change a subscription. Going back closes the poster, and stays on the show.
- **Failed Subscribe:** The details screen says why a subscription could not be added or removed. Before, nothing happened.
- **Screen Readers:** The back button and the poster on the details screen have a name.

## [1.11.46] - 2026-12-25
### Changed
- **Watchlist on the Shared Parts:** The cards in both lists look like the ones on Home and in Search.

### Fixed
- **Failed Load in the Watchlist:** The error is shown in place of the missing list. Before, "No subscriptions yet" stood under it.
- **Retry in the Watchlist:** "Retry" shows that the lists are loading. It showed "No subscriptions yet" until the answer came.
- **Empty Lists in the Watchlist:** An empty list can be pulled down to refresh.
- **Shows Without a Rating:** Their cards no longer keep an empty line for it.

## [1.11.45] - 2026-12-25
### Changed
- **Search on the Shared Parts:** Search uses the same show card as Home, with the same distance between cards.

### Fixed
- **Retry in Search:** "Retry" after a failed search sends the search again. It did nothing before.
- **Clear Button:** Screen readers now read out the button that empties the search field.

## [1.11.44] - 2026-12-25
### Changed
- **Home on the Shared Parts:** Home uses the shared show card, profile photo and button. The texts on a card are a little larger, and the "Apply" button has dark text that is easier to read on the blue.
- **Text Sizes on Home:** The greeting is a little smaller, "Results" and "Filters" a little larger, so that all of them are sizes from the theme.

### Fixed
- **Buttons with Names:** Screen readers now read out the profile photo, the bell and the filter icon on Home. They had no name.
- **Long Names:** A very long name no longer pushes the bell off the screen.

## [1.11.43] - 2026-12-25
### Added
- **Shared Parts:** The show card, the poster, the round profile photo and the main buttons exist once in `:core:ui`, with previews in Android Studio. The screens still draw their own copies and move over one at a time.
- **Picture Tests:** The tests draw the shared parts and compare them with saved pictures, so a change in how one looks fails the build until the new picture is saved.

## [1.11.42] - 2026-12-25
### Changed
- **One Theme:** Parts of the screens that have no color of their own now get the app's blue and greys. They used to get red from the old theme, such as the text selection handles, or a purple grey from Material, such as the refresh circle and the filter chips that are not selected.
- **Colors in One Place:** Each color exists once. Four of them had two names or were written out again in the screens.

### Fixed
- **White Start:** The window is dark while the app starts, instead of white.
- **System Bars:** On a phone in light mode, the navigation buttons at the bottom now fit the dark app too.
- **Launcher Icon:** The background is the app's dark grey. The color was written in the wrong order and came out as an almost transparent blue.

## [1.11.41] - 2026-12-25
### Changed
- **AndroidX Versions:** Activity 1.13.1, Lifecycle 2.11.1, DataStore 1.3.0 and the two AndroidX test libraries are on their newest stable versions. The version list showed much older ones than the app really used.
- **Smaller Details Request:** The details screen no longer asks TMDB for the list of videos, which nothing showed.

### Removed
- **Unused Code:** Two requests that nothing sent, fields of server answers that nothing read, five colors in the code, the template's `colors.xml` and launcher drawables, and two test helpers.

## [1.11.40] - 2026-12-25
### Changed
- **Typed Screens:** Screens open through types instead of text addresses such as `"detail/{showId}"`, so a wrong name or a missing id does not compile.

### Fixed
- **Links:** A `pekseries://show/` link whose id contains `/`, `?` or `#` no longer crashes the app. A web page could open such a link.

## [1.11.39] - 2026-12-25
### Changed
- **Module Dependencies:** Every module lists only what its own code uses. `:app` no longer lists the database, settings, network and model modules, and Profile no longer lists Firebase.
- **hiltViewModel:** It comes from its own small library now instead of the one for the navigation library.

### Removed
- **Unused Libraries:** The adaptive navigation library, which nothing used, `room-ktx`, which is empty since Room 2.7, and the setup for on-device tests, which do not exist.

### Fixed
- **Module Diagram:** `ARCHITECTURE.md` showed that `:core:data` uses the database. It does not.

## [1.11.38] - 2026-12-25
### Changed
- **TVMaze API Models:** The classes that describe TVMaze answers moved from `:core:model` to `:core:network`, next to the TMDB ones. Episodes have their own API class now instead of filling the app's `Episode` directly.
- **Plain Kotlin Modules:** `:core:model`, `:core:domain` and `:core:testing` no longer use the Android plugin, so Android code cannot get into them.

### Removed
- **Shrinker Rules For `:core:model`:** Nothing fills these classes by field name any more, so R8 may shorten them like the rest of the app.

## [1.11.37] - 2026-12-25
### Changed
- **Faster Pull Request Checks:** Unit tests, the debug build with lint, and the release build now run at the same time instead of one after the other.
- **Checks On `main`:** The next merge no longer stops a run on `main`, so the build results it saves are there for the next pull requests.
- **Shared Setup For CI:** The steps that prepare Java, Gradle and the placeholder Firebase config are now in one action instead of a copy in every job.

## [1.11.36] - 2026-12-25
### Changed
- **Show Ids:** TMDB and TVMaze ids now have their own types in the code, so the build fails when one is used in place of the other. Nothing changes in the app, and saved subscriptions, notifications and links stay the same.

## [1.11.35] - 2026-12-25
### Removed
- **Email Sign-In:** Google is now the only way to sign in. The email and password fields, "Create Account" and "Forgot password?" are gone. Anyone who is already signed in stays signed in.

### Changed
- **Login Screen:** One "Sign in with Google" button that shows when it is working, with errors right below it.

## [1.11.34] - 2026-12-25
### Changed
- **Google Sign-In:** "Sign in with Google" now uses Android's Credential Manager, because Google removed the old way from its newest library. Accounts and saved data stay the same.

### Fixed
- **Closing the Account Picker:** Closing Google's account picker without choosing no longer shows "Google sign-in failed (code 12501)".
- **Phones Without Google Services:** The login screen now says that Google sign-in is not available and suggests the email instead of showing a code.

## [1.11.33] - 2026-12-25
### Added
- **Show Details Without Internet:** A show you opened before opens with its saved text and episodes and says "No internet". When the connection is back, it updates by itself. The subscribe button is off until then.

### Changed
- **Saved Details First:** Show details appear at once from the phone while the app asks for newer ones, and they stay on screen if that fails.

### Fixed
- **Endless "Loading...":** A show that could not be loaded now says why and has a Retry button.
- **False "Unavailable" Message:** Every show said for a moment that subscriptions are unavailable while it was loading. Now only a show that really cannot be tracked says so.

## [1.11.32] - 2026-12-25
### Added
- **Baseline Profile:** The app brings a list of the code its main screens use, so the phone prepares that code when the app is installed or updated. The first starts after that are about 16% faster.

## [1.11.31] - 2026-12-24
### Changed
- **Saved Statistics First:** Profile shows the saved statistics at once and updates them if the server has newer ones. It no longer asks the server for every subscribed show just to count them.

### Fixed
- **Zeros Without Internet:** Profile keeps the saved statistics instead of showing 0 series and 0 episodes.
- **Year Filter:** The list of years on Home always starts with the current year, so 2027 will not be missing.

## [1.11.30] - 2026-12-24
### Changed
- **Less Redrawing:** Show cards stay as they are when the server sends the same shows again, and the Watchlist placeholders no longer rebuild on every frame of their animation. Screens stop following updates while the app is in the background.

## [1.11.29] - 2026-12-24
### Added
- **Watchlist Without Internet:** The Watchlist opens with the lists saved from the last time and says "No internet". When the connection is back, it updates by itself.

### Changed
- **Saved Lists First:** The Watchlist shows the saved lists at once while it asks the server for new ones. Refreshing always asks the server, and the lists stay on screen if that fails.

### Fixed
- **Empty Watchlist Without Internet:** It said "No subscriptions yet" when none of the shows could be loaded.

## [1.11.28] - 2026-12-24
### Added
- **Home Without Internet:** Home opens with the shows saved from the last time and says "No internet" above the list. When the connection is back, it updates by itself.

### Changed
- **Saved Shows First:** Home shows the saved list at once while it asks the server for a new one. Pulling down to refresh always asks the server, and the list stays on screen meanwhile.

## [1.11.27] - 2026-12-24
### Added
- **HTTP Cache:** Answers from TMDB and TVMaze are kept on the phone and reused for as long as the server allows, so the same data is not downloaded again and again.
- **Retry:** When a server is busy, the app asks up to two more times before it shows an error.

### Changed
- **Time Limit:** A request that takes longer than 20 seconds in total now ends with an error instead of loading on.

## [1.11.26] - 2026-12-24
### Changed
- **Faster Home:** The Home lists need two requests instead of up to sixty. Each show used to be looked up on TVMaze only to see whether you are subscribed to it. Shows that TVMaze does not know are now listed too.
- **TMDB Id in Subscriptions:** A subscription also stores the show's TMDB id. The app adds it to older subscriptions in the background after sign-in.

## [1.11.25] - 2026-12-24
### Added
- **Startup Benchmark:** The new `:benchmark` module measures how long a cold start takes, on a release-like build that installs without the release key. The Home screen now reports when its shows are loaded.

## [1.11.24] - 2026-12-24
### Added
- **Crash Reports:** Release builds send crashes and unexpected errors to Firebase Crashlytics. Debug builds send nothing, and expected failures, such as being offline, are not reported.

## [1.11.23] - 2026-12-24
### Security
- **Push Job Packages:** Updated `@fastify/busboy`, `protobufjs` and `semver`, which had known security holes. They come in through the Firebase libraries.

## [1.11.22] - 2026-12-24
### Added
- **Firestore Rules Deploy:** GitHub Actions deploys `firestore.rules` together with the push job, after approval. The rules are checked for errors before anything is published.

## [1.11.21] - 2026-12-24
### Added
- **Push Job Deploy:** GitHub Actions deploys the push job when a change to it reaches `main`, after it is approved. It signs in to Google Cloud without a stored key.

## [1.11.20] - 2026-12-24
### Added
- **Release Checks:** A release is refused when its commit is not on `main`, CI has not passed on it, the tag does not match the version, or the changelog has no entry for it.
- **Release Approval:** The upload to Google Play waits until it is approved on GitHub. A release is refused when no approver is set up.

### Changed
- **Staged Rollout:** A production release goes to 10% of users first instead of everyone. The share can be chosen when the release starts.

## [1.11.19] - 2026-12-24
### Added
- **Test Coverage:** Kover measures how much of the code the unit tests cover. CI shows the number and fails when it falls below 50%.

## [1.11.18] - 2026-12-24
### Added
- **Code Format:** Spotless formats the Kotlin code with ktlint, and CI fails when a file is not formatted. Run `./gradlew spotlessApply` to fix it.

### Changed
- **Reformatted Code:** All Kotlin files follow the new format. The app works the same.

## [1.11.17] - 2026-12-24
### Changed
- **Compose And Navigation:** Compose is updated to 2026.09 and navigation to 2.10. Newer Compose versions need Android 37.1, so they wait.

## [1.11.16] - 2026-12-24
### Changed
- **App Libraries And Build Tools:** Kotlin 2.4, Gradle 9.9, Android Gradle plugin 9.5, Hilt 2.61, Firebase 35, OkHttp 5 and smaller updates, now compiled against Android 37. Compose and navigation stay as they are until the screens are checked on a phone.

## [1.11.15] - 2026-12-24
### Changed
- **Push Job Libraries:** `firebase-admin` is updated from 12 to 14, and the job now uses its new API. The old call no longer exists there and would have stopped every notification. A new test runs the whole function, so CI catches this kind of break.

## [1.11.14] - 2026-12-24
### Added
- **detekt:** every pull request now checks the Kotlin code for common problems. Older findings are listed in `config/detekt/baseline.xml`, so only new ones fail.
### Removed
- **Unused Code Found By detekt:** a `DropdownFilter` parameter that was never shown, and a light color scheme that was never applied.

## [1.11.13] - 2026-12-24
### Added
- **Dependabot:** weekly pull requests with updates for the app libraries, the push job and the GitHub Actions. Small updates arrive grouped, major ones one by one.

## [1.11.12] - 2026-12-24
### Changed
- **PR Checks Without Secrets:** the build, tests, lint and R8 check on pull requests now use a placeholder Firebase config and no TMDB key. Pull requests from Dependabot and forks can pass, and the real values are only used for releases.

## [1.11.11] - 2026-12-24
### Changed
- **Push Job Tests In CI:** the tests for the episode push job ran only by hand. They now run on every pull request, on the same Node version as the deployed function.

## [1.11.10] - 2026-12-24
### Security
- **Firestore Rules In The Repo:** the rules lived only in the Firebase console. They are now in `firestore.rules`, so changes get reviewed. The rules themselves are the same: a signed-in user can read and write only their own data.

## [1.11.9] - 2026-12-24
### Security
- **Messaging Service Closed To Other Apps:** `PekFirebaseMessagingService` was exported, so any app on the device could start it. It is now private to the app. Firebase starts it from inside the app, so push delivery does not change.

## [1.11.8] - 2026-12-24
### Fixed
- **Missed Pushes For Late US Shows:** the push job asked TVMaze for "today" only, so an episode airing just before midnight in New York was gone from the list by the next run. It now asks for every local date the hour can fall on.
- **Missed And Repeated Pushes Around The Hour:** the job counted back from the moment it happened to start, so a late start left a gap and an episode exactly on the edge could be sent twice. It now covers whole clock hours based on the scheduled time.
- **No Pushes For TV Outside The US:** the job only read the US TV schedule. It now also covers Canada, the UK, Australia, Turkey, Russia, South Korea and Japan. Streaming was already worldwide.
- **One Failed Request Lost The Whole Hour:** failed or rate limited TVMaze requests are now retried, and one schedule that stays down no longer stops the others. If all of them fail, the run is reported as failed instead of successful.

### Changed
- Push text no longer includes a time. It was the server's time (UTC) rather than the user's, and about half of the streaming entries have no real air time.
- The push job now has unit tests (`npm test` in `functions/`).

## [1.11.7] - 2026-12-24
### Fixed
- **Home Said "Nothing Here" On A Failed Load:** when every show on the page failed its lookup, for example because TVMaze was rate limiting, the failures were dropped and Home showed the empty state. It now shows the error with Retry.
- **Wrong List After Switching Quickly:** a slow earlier load could finish last and replace the category or filter picked after it. Starting a load now cancels the previous one.
- **Retry And Pull-To-Refresh Forgot The Selection:** Retry always loaded "Airing Now", and pull-to-refresh did so whenever filters were on. Both now repeat the last request.

## [1.11.6] - 2026-12-24
### Fixed
- **Push Tap Opened The Wrong Show:** the Cloud Function sends the bare TVMaze id, but the detail screen reads an id without the `tvmaze_` prefix as a TMDB one, so tapping a notification opened an unrelated show or "not found". `MainActivity` now marks the id as a TVMaze one, which also covers notifications already on the device and needs no function deploy.

### Changed
- `TVMAZE_ID_PREFIX` now lives once in `:core:model` instead of being copied in the data, domain and detail modules.

## [1.11.5] - 2026-08-20
### Changed
- **Cloud Functions Runtime → Node 22:** Node 20 was deprecated on 2026-04-30 and is decommissioned on **2026-10-30**, after which the function can no longer be deployed at all. Bumped `functions/package.json` engines to `22`. The library versions are deliberately left alone: `firebase-admin@14` and `firebase-functions@7` are both major upgrades with breaking changes, and are not worth bundling into an outage fix.

## [1.11.4] - 2026-08-20
### Fixed
- **Cloud Function Crashed On Every Streaming Episode:** `/schedule` returns the show on `ep.show`, but `/schedule/web` nests it under `ep._embedded.show`. The function merged both feeds and read `ep.show.id` unconditionally, so the first web entry threw `TypeError: Cannot read properties of undefined (reading 'id')` and the outer catch aborted the whole hourly run. Confirmed in production logs on 2026-08-20, where four of the seven runs between 01:12 and 07:12 UTC aborted with this error. `ep.show.id` is only reached for episodes inside the hourly window, so a run crashed exactly when a streaming episode aired in that hour — measured against live TVMaze data, **22 of 24 hourly windows contained one**, covering 229 streaming episodes that could not notify. Broadcast-TV entries are iterated first and were largely unaffected, which is why some runs still reported a non-zero count. The show is now resolved from either shape.
- **One Bad Send Aborted The Remaining Notifications:** `admin.messaging().send()` was awaited unguarded inside the loop, so a single failure discarded every notification still queued for that hour. Each send is now individually guarded and logged.

## [1.11.3] - 2026-08-20
### Fixed
- **Push Notifications Stopped Entirely After A Reinstall:** FCM binds topic subscriptions to the *registration token*, not to the account. A reinstall (or cleared data, or a periodic rotation) issues a new token that starts with **no** subscriptions, and FCM does not carry the old ones across. `onNewToken` only wrote a log line, and the sole re-subscribe path was an explicit sign-in whose result was discarded — so all topics were orphaned silently and permanently.
  - `TopicSynchronizer` now reconciles topics whenever the user becomes signed in, which covers every app start rather than only an interactive login. `subscribeToTopic` is idempotent, so repeating it is free.
  - `onNewToken` now triggers reconciliation on an application-scoped coroutine, so it survives the service callback.
  - The sign-in path logs a reconciliation failure instead of discarding it.
  - Reconciliation respects the push toggle: with notifications off, the reconciled state is "unsubscribed from everything".

### Added
- Six regression tests around `FcmTopicSynchronizer` covering signed-out no-op, disabled-preference handling, failure not propagating out of `Application.onCreate`, idempotent `start()`, and reconciliation firing on the signed-in transition.

## [1.11.2] - 2026-08-18
### Added
- **CI on GitHub Actions:** `pr.yml` runs on every pull request and push to `main` — assembles `devDebug`, runs all 93 unit tests, lints, and then assembles `prodRelease` so R8 breakage is caught in CI rather than after a store upload. Test results are published as a check, and reports are uploaded on failure.
- **Release Pipeline:** `release.yml` triggers on a `v*` tag (or manually with a track selector), builds a signed `bundleProdRelease`, verifies the signature, and uploads to Google Play with the R8 `mapping.txt` so crash reports deobfuscate. `VERSION_BUILD` is stamped from the run number, guaranteeing a strictly increasing `versionCode`.
- **CI Documentation:** README now lists every required repository secret, how to generate it, and the release procedure.

### Notes
- Secrets reach the build as environment variables, never files — build-logic reads the environment before `secrets.properties`. Verified locally by building with `secrets.properties` removed entirely and only `TMDB_API_KEY` exported. `google-services.json` and the keystore must be files, so they are decoded from base64 secrets and deleted in an `always()` cleanup step.
- Signing was verified end to end with a throwaway keystore: `apksigner` confirms the APK carries an APK Signature Scheme v2 signature.
- The bundle signature check uses `jarsigner -verify | grep "jar verified"`. Testing against a real unsigned bundle showed that neither the filename (an unsigned `.aab` keeps the same name) nor the exit code (`jarsigner` exits 0 and prints "no manifest.") distinguishes signed from unsigned.

## [1.11.1] - 2026-08-18
### Fixed
- **Push Toggle Froze The UI:** the switch renders from the preferences Flow, but `setPushEnabled` reconciled FCM topics *first* — a Firestore read plus one round trip per subscribed show — and only wrote the preference afterwards, while the switch was disabled throughout. The preference is now written first so the switch moves instantly; topic reconciliation continues in the background and rolls the preference back only if it fails.
- **Login Screen Flashed On Every Launch:** `isUserLoggedIn` was seeded with `false` and only corrected once the auth listener fired, so an already-signed-in user saw the login screen for a moment on every cold start. Introduced in 1.10.1 when the one-shot `currentUser` read was replaced by an `AuthStateListener`; now seeded synchronously via `AuthRepository.isSignedInNow()`.
- **Profile Name Off-Centre:** the edit button pushed the name to the left. A leading spacer matching the icon's 48dp touch target keeps the name centred with the button beside it. Long names now ellipsize instead of wrapping.
- **Log Out Button Floated Mid-Page:** moved into the Scaffold's `bottomBar`, so it stays pinned to the bottom instead of trailing the scrolling content.
- **Home Avatar Did Nothing:** `HomeScreen` already had an `onNavigateToProfile` handler on the avatar, but `PekSeriesApp` never passed one, so the default no-op ran. Tapping it now opens the Profile tab.
- **Filter Dropdowns Covered The Screen:** the year list renders nearly 40 entries with no height limit. Capped to five rows; Material's menu content already scrolls.
- **Home Greeting Ignored Profile Edits:** `HomeScreen` read `FirebaseAuth` directly, so a name or photo customised on the profile screen never appeared in the greeting. It now reads the same `UserProfileRepository` as the profile screen, and `:feature:home` no longer depends on `firebase-auth` at all.

## [1.11.0] - 2026-08-18
### Added
- **Test Suite:** 92 unit tests across 13 classes, covering the domain algebra, error mapping, DTO mappers, DAO behaviour, preference persistence, and every ViewModel including its failure paths. The project previously had zero real tests — only 24 generated stubs asserting `2 + 2 == 4`.
- **`:core:testing` Module:** shared hand-written fakes (`FakeShowRepository`, `FakeSubscriptionRepository`, `FakeAuthRepository`, `FakeUserProfileRepository`), `TestData` builders, and a `MainDispatcherRule`. A module under test now declares a single `testImplementation(projects.core.testing)`; the feature convention plugin wires it automatically.
- **Regression Tests For Fixed Bugs:** each significant bug from 1.10.x is pinned by a test — search debouncing to a single request, watchlist surfacing rather than swallowing failures, empty-vs-error being distinguishable, the push toggle reaching the topic layer, `CancellationException` being rethrown, and the watch-stats runtime fallback.
- **Documentation:** a real `README.md` (setup, variants, versioning, secrets, commands) and `ARCHITECTURE.md` covering the module graph, dependency rules, the error-handling model, the notification flow, and the AGP 9 convention-plugin caveat. Both include Mermaid diagrams.

### Changed
- **Robolectric:** upgraded to 4.16.1 for SDK 36 support, then pinned tests to `@Config(sdk = [35])` because emulating SDK 36 requires Java 21 while the toolchain is Java 17.
- **Test Configuration:** `failOnNoDiscoveredTests` is disabled in the library convention plugin, so an aggregate `./gradlew test` does not fail on modules that legitimately carry no unit tests.
- Library modules now set `testOptions.unitTests.isIncludeAndroidResources = true` for Robolectric.

## [1.10.1] - 2026-08-18
### Fixed
- **Push Notifications Did Nothing When Tapped:** `showNotification()` built a notification with no `setContentIntent`, so there was no `PendingIntent` anywhere in the app. Because the Cloud Function sends *data-only* messages, FCM never auto-displayed a notification either, meaning the `showId` extra `MainActivity` read was never populated by anyone. Deep linking was non-functional in every case, not merely on the foreground path.
- **Warm-Start Taps Were Ignored:** `MainActivity` only read the intent in `onCreate`. Added `launchMode="singleTop"` plus an `onNewIntent` override, so tapping a push while the app is already running now navigates.
- **Notifications Could Be Delayed For Hours:** the Cloud Function sent data-only messages at default priority, which Doze defers. Added `android: { priority: "high" }`.
- **Duplicate Push Notifications:** the function ran every 60 minutes but looked back 65, so anything airing in the 5-minute overlap was notified twice. The lookback now matches the schedule.
- **Push Toggle Did Nothing:** the profile switch wrote a `SharedPreferences` boolean that nothing ever read. Since delivery is driven by FCM topics, it now subscribes/unsubscribes every topic, persists only after the topic change succeeds, and is disabled while in flight.
- **Notifications Stacked Unboundedly:** each push used `Random.nextInt()` as its id. Now keyed on the show, so a newer episode replaces the previous entry.
- **Wrong Notification Icon:** used `ic_launcher_foreground`, which renders as a white blob in the status bar. Switched to the existing `ic_notification`.
- **Unscoped Database Write:** the FCM service wrote history from a bare `CoroutineScope(Dispatchers.IO)` that could be killed mid-insert when the process was torn down.
- **Stale Login State:** `LoginViewModel` read `auth.currentUser` once at construction, so the flag could drift after a token expiry. Now backed by an `AuthStateListener`.
- **Cloud Function Log Bug:** a template literal in double quotes never interpolated, logging a literal `${notificationsSent}`.

### Added
- **Profile Editing:** display name and photo can be changed and are stored in DataStore, overriding the Google/email values and surviving re-login. Clearing an override restores the provider's value. Name changes are mirrored to Firebase on a best-effort basis.
- **Email Auth Hardening:** new `AuthRepository` in the domain layer. Adds client-side email/password validation, a loading state, disabled controls while submitting, password reset, and email verification on signup. Firebase auth exceptions map to typed `DataError.Auth` cases, so users see "That email or password is not right" instead of a raw exception string.
- **Deep-Link Contract:** `pekseries://show/{showId}`, declared in the manifest and built by `:core:work` as an implicit intent, avoiding a `core -> app` dependency. Links tapped while signed out are held and honoured after login.

### Removed
- All 24 `ExampleUnitTest`/`ExampleInstrumentedTest` stub files. They asserted `2 + 2 == 4`, and were additionally triggering an internal lint FIR crash during parallel analysis.

## [1.10.0] - 2026-08-18
### Added
- **Domain Layer:** New `:core:domain` module holding `PekResult`, a typed `DataError`, the repository interfaces and `GetWatchStatsUseCase`. Feature modules now depend on `:core:domain` instead of `:core:network`, so a screen can be built against an interface rather than a concrete Retrofit/Firestore class.
- **Data Layer:** New `:core:data` module implementing those interfaces. `:core:network` is now purely Retrofit APIs and DTOs, with base URLs moved into `BuildConfig`.
- **Typed Error Handling:** Repositories return `PekResult` instead of swallowing exceptions. `DataError` distinguishes Network, RateLimited, NotFound, Unauthenticated and Server, so the UI can finally tell "nothing found" apart from "the request failed".
- **Shared State Components:** `PekLoadingView`, `PekErrorView` and `PekEmptyView` in `:core:ui`, with one `DataError.toUserMessage()` mapping so every screen words the same failure identically.
- **Firebase via Hilt:** `FirebaseModule` provides Auth, Firestore and Messaging, replacing `getInstance()` calls in repository field initialisers that made unit testing impossible.

### Fixed
- **Home Screen Rendered Nothing On Failure:** `HomeScreen`'s `when` ended in `else -> Unit`, so Loading, Empty and Error all drew a blank screen. The branch is now exhaustive with a retry action.
- **Watchlist Swallowed Every Error:** `loadData` caught exceptions into an empty block, silently leaving stale lists on screen. Failures are now surfaced with a retry.
- **Search Race Condition:** Replaced the manual `searchJob?.cancel()` + `delay(500)` with `debounce` + `flatMapLatest`, so a slow response for an earlier query can no longer land after a newer one and overwrite its results.
- **Coroutine Cancellation:** The old repository caught bare `Exception`, which swallowed `CancellationException` and broke structured concurrency. `runCatchingData` rethrows it.
- **Inconsistent Watch Stats:** Profile and Watchlist each computed hours differently — one summed real episode `runtime`, the other multiplied by a hardcoded 45 minutes — so the same user saw two different figures. Both now use `GetWatchStatsUseCase`.

### Removed
- **Dead Watched-Episodes Feature:** `markEpisodeAsWatched` had no callers, so nothing ever wrote to `watched_episodes`, yet `getWatchedEpisodeIdsFromFirebase()` was called *inside* the per-show loop — 15 identical Firestore queries per home screen load, all to compute an `isWatched` flag that was always false.
- **Superseded Firestore Notification Methods:** `saveNotification`, `getNotifications`, `clearNotifications` and the `PekNotification`/`EpisodeNotificationData` types, all unused since notification history moved to Room in 1.8.0.
- Deleted the 452-line `SeriesRepository` god object, including ~70 lines of commented-out dead code.

## [1.9.0] - 2026-08-18
### Added
- **Convention Plugins:** Introduced a `build-logic` included build exposing `pekseries.android.{application,library,library.compose,feature,hilt,room,firebase}`. Module build files dropped from ~35 lines of duplicated `android {}` config to under 15 lines of real dependencies.
- **Build Flavors:** Added a `dev`/`prod` flavor dimension. `dev` carries a `-DEV` versionName suffix and an `ENVIRONMENT` BuildConfig field; an opt-in `pekseries.devSeparateApplicationId` property enables side-by-side installs once a `.debug` client is registered in Firebase.
- **Externalised Versioning:** Moved versionCode/versionName into a committed `version.properties`, so CI can cut a release by editing one line instead of rewriting Kotlin.
- **Secret Management:** Replaced `local.properties` with `secrets.properties` (gitignored) plus a committed `secrets.properties.example`. Every key resolves from the environment first, so CI never writes a credential to disk.
- **Release Signing:** Added an environment-driven signing config. When credentials are absent the config is skipped, so release builds still assemble unsigned for local verification rather than failing.
- **R8 Configuration:** Wrote real ProGuard rules, with module-owned `consumer-rules.pro` in `:core:model`, `:core:network` and `:feature:notifications` so keep rules travel with the code they protect.

### Fixed
- **Release Build Never Compiled:** `NetworkModule` imports `ChuckerInterceptor` unconditionally, but `:core:network` declared Chucker as `debugImplementation` only. Added the matching `releaseImplementation(chucker-release)` no-op artifact. Prior to this, every release variant failed at `compileReleaseKotlin`.
- **R8 Would Have Silently Broken All API Parsing:** Minification was enabled against an empty rules file. Every DTO matches JSON by field name with no `@SerializedName`, so R8 renaming would have yielded objects full of nulls — visible only in release. Verified against `mapping.txt`: 2320 DTO members retained their names, zero Gson-facing members renamed.

### Changed
- **Build Performance:** Enabled the Gradle configuration cache and dropped the deprecated `configureondemand`. Incremental `assembleProdRelease` went from 1m47s to 1s on a warm cache.
- **Dependency Hygiene:** Removed unused Media3/ExoPlayer, AppCompat, Material and WorkManager entries from the version catalog. Renamed the opaque `library`/`library-no-op` Chucker aliases to `chucker-debug`/`chucker-release`.
- **Type-safe Project Accessors:** Modules are now referenced as `projects.core.model` rather than `project(":core:model")`.
- **Scoped .gitignore:** Replaced a blanket `*.json` rule, which would have swallowed Room schemas and CI configs, with targeted `google-services.json` entries.

## [1.8.3] - 2026-06-29
### Added
- **Optimized Network Layer:** Reimplemented `SeriesRepository` methods using `coroutineScope` and `async/await` to perform parallel API requests.
- **Request Throttling:** Implemented `chunked(5)` batching for TVMaze API requests to prevent `429 Too Many Requests` errors while maintaining high performance.

### Fixed
- **Episode Metadata:** Fixed an issue where episode release dates and times were showing as "TBA" in `DetailScreen` by correctly mapping `airdate` and `airstamp` fields in `SeriesRepository`.

## [1.8.2] - 2026-06-29
### Fixed
- **Google Authentication:** Fixed an issue where logging out and attempting to log back in via Google bypassed the account picker.
- Forced `GoogleSignInClient.signOut()` invocation during the logout process to clear the locally cached Google account session.

### Changed
- Updated `LoginViewModel` logout method signature to require `Context` for correct Google session clearing.

## [1.8.1] - 2026-06-29
### Added
- **Local Notification History:** Refactored `NotificationsViewModel` to observe data directly from the Room database, ensuring instant UI updates.
- **Custom Branding:** Configured custom app icon for push notifications via `AndroidManifest` metadata.

### Changed
- **Performance:** Decoupled notification history from Firestore, reducing network latency and dependency on internet connection for viewing history.

## [1.8.0] - 2026-06-29
### Added
- **Notification History:** Integrated Room Database to store all incoming FCM push notifications locally.
- **Persistence Layer:** Added `NotificationEntity` and `NotificationDao` to manage notification history.
- **Background Sync:** Updated `PekFirebaseMessagingService` to perform silent database writes on the IO thread upon receiving new messages.

## [1.7.3] - 2026-06-28
### Added
- **Accurate Watch Time Calculation:** Replaced hardcoded "45 minutes per episode" logic with dynamic calculation based on real `runtime` data fetched from the TVMaze API.
- **Data Model Update:** Added `runtime` field to `Episode` and `TvMazeEpisodeDto` models.

### Changed
- **Profile Stats Engine:** Refactored `ProfileViewModel` to compute total viewing time using real-time episode metadata, providing accurate user statistics.
- **Data Concurrency:** Optimized repository data fetching using `async/await` to process series data in parallel, improving overall UI responsiveness.

## [1.7.2] - 2026-06-28
### Added
- **Smart Filter Panel:** Introduced a `ModalBottomSheet` on the Home screen to encapsulate Genre, Type, and Year filters, significantly improving the screen's real estate.
- **Filter Indicators:** Added dynamic visual cues (a yellow dot and tinted `FilterList` icon) to inform the user when custom filters are actively applied.
- Added a "Clear All" button inside the filter sheet for quick resets.

### Changed
- Refactored `HomeScreen` layout to prioritize content discovery and reduce top-bar clutter.

## [1.7.1] - 2026-06-28
### Added
- **Watchlist Swiping:** Implemented `HorizontalPager` in `WatchlistScreen` allowing smooth swipe navigation between "Upcoming" and "Subscriptions" tabs.
- **Smart Shimmer Effect:** Added a custom lightweight `Modifier.shimmerEffect()`. The shimmer is displayed only on the initial load to improve UX.
- **Pull-to-Refresh:** Integrated Material 3 `PullToRefreshBox` allowing manual list updates without triggering the initial shimmer state.

### Changed
- **Network Optimization:** Refactored `WatchlistViewModel` to fetch upcoming episodes and user subscriptions concurrently using Kotlin Coroutines `async/await`, significantly reducing the total load time.

## [1.7.0] - 2026-06-24
### Added
- **Cloud Push Notifications:** Implemented `PekFirebaseMessagingService` to receive real-time push notifications using Firebase Cloud Messaging (FCM).
- **Notification Deep Linking:** Clicking on a new episode notification now automatically navigates the user directly to that specific show's `DetailScreen`.
- **FCM Topic Synchronization:** Added `syncSubscriptionsWithFcm()` in the repository to automatically sync the user's Firestore watchlist with FCM topics (e.g., `show_{id}`).
- **Runtime Permissions:** Added `POST_NOTIFICATIONS` permission request in `MainActivity` to fully support Android 13 (API 33) and above.
- **Serverless Backend:** Deployed a Firebase Cloud Function (`checkNewEpisodes`) via Google Cloud Shell that checks the TVMaze API hourly and triggers topic-based push notifications.

### Changed
- **Notification Architecture:** Migrated the episode release tracking from a client-side "pull" model (local background work) to a highly efficient server-side "push" model.
- Updated `PekSeriesApp` navigation and `MainActivity` to accept and process `showId` arguments from incoming intents.

### Removed
- Removed local alarm scheduling logic: completely deleted `AlarmReceiver.kt`, `PekAlarmManager.kt`, and `BootReceiver.kt`.
- Removed `SCHEDULE_EXACT_ALARM` permission from `AndroidManifest.xml` to strictly comply with updated Google Play Store policies.

## [1.6.0] - 2026-05-12
### Added
- **Multi-module Architecture:** Completely restructured the project into independent modules to improve build speed, scalability, and code isolation.
- Created core functional modules: `:core:network`, `:core:model`, `:core:ui`, and `:core:work`.
- Extracted UI screens into fully isolated feature modules: `:feature:search`, `:feature:watchlist`, `:feature:profile`, `:feature:home`, and `:feature:auth`.

### Changed
- The `:app` module now acts solely as an application shell, handling only DI initialization (`PekApplication`), the entry point (`MainActivity`), and global Navigation (`PekSeriesApp`).
- Fixed Hilt ViewModel injection crashes by migrating from `viewModel()` to `hiltViewModel()` across all Jetpack Compose screens.

### Removed
- Removed the `USE_EXACT_ALARM` permission from the manifest to strictly comply with Google Play Store policies (the app now safely relies solely on `SCHEDULE_EXACT_ALARM`).

## [1.5.0] - 2026-05-10
### Added
- **Dagger Hilt (Dependency Injection):** Migrated the app to a modern DI architecture. Created `PekApplication` (`@HiltAndroidApp`) and extracted `NetworkModule` to manage Retrofit and OkHttp clients.
- **KSP Support:** Migrated from the deprecated KAPT to KSP (Kotlin Symbol Processing), significantly improving project compilation time.
- **Developer Tools:** Integrated `Chucker` for on-device network inspection and `Timber` for smart, lifecycle-aware logging across the app.

### Changed
- **Core Architecture Refactoring:** Made `SeriesRepository` a `@Singleton` that receives dependencies automatically via Hilt, removing hardcoded instantiations and simplifying future testing.
- **ViewModels Update:** Refactored all ViewModels (e.g., `WatchlistViewModel`) to use `@HiltViewModel` and injected them into Jetpack Compose screens using `hiltViewModel()`.
- **Background Process Optimization:** Updated the system `AlarmReceiver` with `@AndroidEntryPoint` to support field injection.
- **Build System Modernization:** Cleaned up `build.gradle.kts` files, removing the deprecated `kotlinOptions` syntax. The project now strictly uses Java 17 via the unified `kotlin { jvmToolchain(17) }` block. Fully migrated plugin and dependency version management to `libs.versions.toml`.
- Updated `compileSdk` and `targetSdk` to 36.

### Removed
- The deprecated `NetworkClient` singleton class was completely removed as its responsibilities were taken over by `NetworkModule`.

## [1.4.1] - 2026-05-06
### Fixed
- **Critical Background Process Fix:** Fixed the "silent kill" (BroadcastReceiver Timeout) issue caused by the Android OS during background update checks. Implemented the `goAsync()` mechanism to safely keep the process alive.
- **API Rate Limit Bypass:** Added network request throttling (`delay(300)`) in the `SeriesRepository` checking loop to prevent `429 Too Many Requests` errors from TVMaze servers. The app no longer misses episode releases due to server limits.

## [1.4.0] - 2026-05-04
### Added
- **New Notification System:** Completely transitioned from `WorkManager` to exact alarms using `AlarmManager` (`setExactAndAllowWhileIdle`).
- Added a `BootReceiver` to automatically restore background checks after a device reboot.
- The interactive toggle on the Profile screen now physically cancels/starts system alarms via `PekAlarmManager.cancelAlarm()`.

### Changed
- Improved compatibility with aggressive power-saving modes (Doze Mode / App Standby), especially for Samsung devices (One UI).
- Updated the app manifest: added `SCHEDULE_EXACT_ALARM` and `RECEIVE_BOOT_COMPLETED` permissions.

### Removed
- Removed the deprecated `NewEpisodeWorker.kt` file and all related WorkManager dependencies from the UI.

## [1.3.0] - 2026-04-20
### Added
- **Watchlist Screen:** Added "Upcoming" and "Subscriptions" tabs.
- Implemented tracking logic for already sent notifications via `SharedPreferences` (the `notified_episodes` set) to prevent duplicate spam.
- Added background calculation for episode release times, converting `airstamp` (UTC) to the user's local timezone.

## [1.2.1] - 2026-04-10
### Fixed
- Fixed Firebase authentication error (ApiException: 10 / DeveloperError) by updating SHA-1 certificates and the `google-services.json` file.

## [1.2.0] - 2026-04-05
### Added
- **Firebase Integration:** Implemented Google Sign-In authentication.
- **Profile Screen:** Added a profile UI displaying the user's avatar, name, and email.
- Implemented a user statistics card (number of tracked shows, episodes, and hours spent watching).
- Added a Log Out button.

### Changed
- Updated the app's color theme (added `PekYellow` and `CardBg`).

## [1.1.0] - 2026-03-20
### Added
- **Database API Integration:** Configured REST API interactions using Retrofit.
- Integrated the **TVMaze API** to fetch accurate schedules and show metadata.
- Integrated the **TMDB API** to load high-quality posters and translate genres.

## [1.0.0] - 2026-03-01
### Added
- Initialized the Android project using Jetpack Compose.
- Implemented the MVI (Model-View-Intent) architectural pattern.
- Configured dependency management using BOM (Bill of Materials) files.
- Created basic navigation and the main screen framework (`MainActivity`).