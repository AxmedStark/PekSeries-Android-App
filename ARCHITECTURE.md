# Architecture

PekSeries is a multi-module Clean Architecture app. This document explains the
module graph, the rules that keep it from rotting, and why several decisions
were made the way they were.

## Module graph

Dependencies point in one direction only: `app` → `feature` → `core:domain` ← `core:data`.

```mermaid
graph TD
    app[":app"]

    subgraph features["feature/*"]
        auth[":feature:auth"]
        home[":feature:home"]
        search[":feature:search"]
        watchlist[":feature:watchlist"]
        detail[":feature:detail"]
        profile[":feature:profile"]
        notifications[":feature:notifications"]
    end

    domain[":core:domain"]
    data[":core:data"]
    network[":core:network"]
    database[":core:database"]
    datastore[":core:datastore"]
    model[":core:model"]
    ui[":core:ui"]
    work[":core:work"]

    app --> features
    app --> data
    app --> work

    features --> domain
    features --> ui
    notifications --> database

    data --> domain
    data --> network
    data --> database
    data --> datastore
    database --> domain

    domain --> model
    ui --> domain
    work --> domain
    work --> ui
    work --> database

    classDef feature fill:#2d4a3e,stroke:#4a7a63,color:#fff
    classDef core fill:#2b3a52,stroke:#4a6591,color:#fff
    classDef app fill:#4a3a2b,stroke:#8a6a4a,color:#fff
    class auth,home,search,watchlist,detail,profile,notifications feature
    class domain,data,network,database,datastore,model,ui,work core
    class app app
```

### What each module is for

| Module | Responsibility |
|---|---|
| `:app` | Shell only: `Application`, `MainActivity`, navigation graph. Supplies the Hilt bindings that satisfy the domain interfaces. |
| `:core:model` | Plain data classes. No Android, no framework: a plain Kotlin module, like `:core:domain` and `:core:testing`. |
| `:core:domain` | Repository **interfaces**, use cases, `PekResult`, `DataError`, validation. The contract layer. |
| `:core:data` | Implementations of those interfaces. The only module that knows about Retrofit and Firestore together. |
| `:core:network` | Retrofit service definitions, wire DTOs and the HTTP client: cache, time limit, retry. Nothing else. |
| `:core:database` | Room database, entities, DAOs. |
| `:core:datastore` | Typed user preferences over DataStore. |
| `:core:ui` | The one theme (always dark: colors, text styles, window, system bars) plus shared Composables: `ShowCard`, `Poster`, `UserPhoto`, `PekButton`, `PekOutlinedButton`, `PekLoadingView`, `PekErrorView`, `PekEmptyView`. Each has a preview, and picture tests notice when one looks different. |
| `:core:work` | FCM service, the background sync of its topics and the deep-link contract. |
| `:core:testing` | Fakes, test data and `MainDispatcherRule`, shared by every test. |
| `:benchmark` | Measures the installed app from the outside and records its baseline profile. Ships nothing. |
| `:feature:*` | One screen each: Composable + ViewModel. Depends on `:core:domain`, never on `:core:data`. |

## The rules

**1. Features depend on interfaces, never implementations.**
A feature module declares `implementation(projects.core.domain)`. It cannot see
Retrofit or Firestore, which is what makes every ViewModel testable with a fake
and no Firebase runtime.

**2. `core` never depends on `feature`.**
This was violated until 1.9.0 — `:core:work` depended on `:feature:notifications`
just to reach `NotificationDao`, so a core module could not be built without a
feature module. Room moved into `:core:database` to fix it.

**3. Repositories return `PekResult`, they do not throw and they do not swallow.**
This is the most important rule in the codebase.

## Error handling

Before 1.10.0 every repository method looked like this:

```kotlin
suspend fun getTodayEpisodes() = try {
    ...
} catch (e: Exception) { emptyList() }
```

Three problems: the UI could not distinguish "no results" from "the network is
down" and rendered an empty list for both; `CancellationException` was swallowed,
which breaks structured concurrency; and the `Error` branch in `HomeUiState` was
unreachable dead code.

Now:

```kotlin
sealed interface PekResult<out T> {
    data class Success<out T>(val data: T) : PekResult<T>
    data class Failure(val error: DataError) : PekResult<Nothing>
}
```

`DataError` enumerates `Network`, `RateLimited`, `NotFound`, `Unauthenticated`,
`Server`, `Unknown` and a nested `Auth` hierarchy. `runCatchingData` converts
thrown exceptions into typed failures and **rethrows `CancellationException`**.

Each screen maps the result into an explicit UI state — `Loading` / `Success` /
`Empty` / `Error` — and `DataError.toUserMessage()` in `:core:ui` is the single
place that turns an error into user-facing copy.

An `Unknown` failure is logged as an error, so release builds report it to
Crashlytics. The other failures are expected and logged as warnings.

`RateLimited` is called out because TVMaze returns 429 aggressively when
requests are not batched.

## Build logic

`build-logic` is an included build exposing convention plugins, so a module
build file states only what is genuinely specific to it:

```kotlin
plugins {
    alias(libs.plugins.pekseries.android.feature)
}

android {
    namespace = "az.pekstudios.pekseries.feature.watchlist"
}

dependencies {
    implementation(projects.core.domain)
    implementation(libs.coil.compose)
}
```

Available: `pekseries.android.{application, application.compose, benchmark,
library, library.compose, feature, hilt, room, firebase}` and
`pekseries.jvm.library` for a module of plain Kotlin.

A module lists only what its own code uses. Two modules bring more with them:
`:core:domain` brings `:core:model`, and `:core:testing` brings the test
libraries.

> **AGP 9 note.** `CommonExtension` lost both its generics and its
> `defaultConfig { }` Action overloads. The widely-copied Now-in-Android
> signature `CommonExtension<*,*,*,*,*,*>` does **not** compile against AGP 9;
> these plugins use property access instead.

## Notifications

Delivery is entirely server-driven.

```mermaid
sequenceDiagram
    participant CF as Cloud Function<br/>(hourly)
    participant TV as TVMaze API
    participant FCM as Firebase Messaging
    participant App as PekSeries
    participant User

    CF->>TV: GET /schedule
    TV-->>CF: episodes airing now
    CF->>FCM: data message → topic show_{id}<br/>priority: high
    FCM->>App: onMessageReceived
    App->>App: persist to Room
    App->>User: notification + PendingIntent<br/>pekseries://show/{id}
    User->>App: tap
    App->>App: onNewIntent → navigate to detail
```

Five things to know:

**Messages are data-only.** There is no `notification` block, so FCM never
auto-displays anything and `onMessageReceived` always runs. The app builds the
notification itself. This is why `priority: "high"` matters — without it Doze
defers data messages, sometimes for hours.

**The airing time is optional.** One message goes to every time zone, so it
carries `airTime` as a full timestamp and the app adds the local time to the
text. TVMaze has no time for about half of the streaming episodes and fills in
noon, so then the message has no `airTime`. The history shows when the message
arrived.

**Deep links go through a URI, not a class reference.** `:core:work` cannot
reference `MainActivity` without inverting the module dependency, so it fires an
implicit `VIEW` intent at `pekseries://show/{showId}` and `:app` declares the
matching intent-filter. `MainActivity` uses `launchMode="singleTop"` plus
`onNewIntent`, so a tap while the app is running navigates rather than being
dropped. A link tapped while signed out is held and honoured after login.

**Screens have types, not text addresses.** The routes and the graph are in
`PekSeriesNavigation.kt` in `:app`. Features know nothing about navigation: they
get functions such as `onNavigateToDetail`. A link's id can be any text, because
other apps and web pages can send one, and the typed route escapes it.

**The history belongs to an account.** Each row in Room has the id of the user
who was signed in when the message arrived, and the screen shows only theirs. It
stays on the phone after logging out and is back after signing in again. A message
that arrives while nobody is signed in is neither kept nor shown.

Subscriptions are mirrored to FCM topics named `show_{tvMazeId}`. Topics are
per-install, not per-account, so they are left before signing out and synced
again after every sign-in, on every start of the app and for every new FCM token.

**The sync is background work, not a coroutine.** A phone without its topics gets
nothing, and nothing on the screen says so. `TopicSyncScheduler` gives the request
to WorkManager, so it outlives the process and is repeated until the server and
FCM have confirmed every show. The list comes from the server and never from the
phone, because a new phone knows no shows and would call that a success. A second
request runs once a day, for shows that were added on another phone.

**There is no switch for notifications in the app**, because they are what the app
is for. Android has its own, and drops the notifications without a word. So Home
and Notifications show a card (`rememberNotificationBlock`) when Android blocks
them or restricts the app's battery use, and a tap opens the right settings.

Adding or removing a show is two steps, Firestore and then the topic, so it runs
in the `@ApplicationScope` and not in the ViewModel's: leaving the screen must not
stop it in between. The screen says what it wants (`setSubscribed`) instead of
asking for the opposite of what is stored, because the button can be out of date.

## Deleting an account

`DeleteAccountViewModel` belongs to the app and not to Profile, because the
screens are gone as soon as the account is. The order matters:

1. The user chooses their Google account again. Firebase deletes an account only
   shortly after a sign-in, and another account stops everything. The app compares
   the Google ids itself: Firebase does too, but creates a user for the other
   account before it does.
2. The subscriptions and their topics. Only their owner may delete them, so this
   cannot wait until the account is gone.
3. The account.
4. What the phone keeps: name, photo and the notification history. Logging
   out clears the same, except for the history.

A failure stops at its step with the user still signed in, and trying again
starts from the top.

## Two APIs

TMDB has the better catalogue and artwork; TVMaze has the episode schedule. The
app uses both, which means TMDB ids must be translated to TVMaze ids before
episodes or subscriptions are available — via IMDb id, then TVDB id, then a name
search.

That costs several calls per show, so it happens only when a show is opened. The
Home lists do not need it: a subscription stores both ids, in
`users/{userId}/subscriptions/{tvMazeId}` with the field `tmdbId`, and Home marks
subscribed shows by their TMDB id. `TmdbIdBackfill` adds the field to
subscriptions that were saved without it, on app start and after sign-in.

## Saved data and being offline

Every answer is kept in the HTTP cache, so there is no second copy to keep in
step. `LoadFrom` tells a repository call which one is wanted: `Saved` reads only
the phone, `Server` always asks. Home and the Watchlist start both at once and
show the saved list until the new one arrives. If the server cannot be reached,
the saved list stays with a short note, and `NetworkMonitor` starts the update
when the connection is back.

The Profile statistics and the show details also start with saved data, but their
update reuses an answer for as long as the server allows (an hour for TVMaze),
because every episode list would be downloaded again on each visit otherwise.
Those calls take `savedOnly` instead of `LoadFrom`.

The details are a chain of calls, each needing the answer before it, so the saved
chain runs first and the server's chain after it. A tap on the subscribe button
waits for the server's chain, because the saved answer on it may be out of date.

## Testing

`:core:testing` holds the fakes and `MainDispatcherRule`, so a module under test
declares one dependency:

```kotlin
testImplementation(projects.core.testing)
```

Hand-written fakes are preferred over mocks: the tests care about
success / empty / failure behaviour, and a fake expresses those without a
stubbing DSL in every test.

| Layer | What is covered |
|---|---|
| `:core:domain` | `PekResult` algebra, validation rules, watch-stats use case |
| `:core:data` | Exception → `DataError` mapping, DTO → domain mappers |
| `:core:database` | DAO behaviour and Flow emissions (Robolectric) |
| `:core:ui` | Theme colors, error texts, and the look of every shared Composable except the spinner (Roborazzi pictures) |
| `:core:datastore` | Preference round-trips and clearing semantics |
| `:feature:*` | ViewModel state transitions, including every failure path |

Robolectric is pinned to `@Config(sdk = [35])`: emulating SDK 36 requires Java 21
and the project toolchain is Java 17.
