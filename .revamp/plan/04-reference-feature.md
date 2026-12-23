# Wave 3 - The reference feature

One feature, finished to the last detail, before any other screen starts. Every later screen copies its shape, so mistakes here multiply. Tasks run one after the other.
Needs the owner: a look at the Routes screen (P3-02 screenshots) before wave 4.
FS = `$H/.revamp/research/02-feature-spec.md`.

### P3-01 Shared domain UI
Depends: P1-05, P1-07, P2-05. Skills: build-feature. Tests: own.
**Goal** Components that several features need and that know domain models.
**Owns** `core/ui/**`
**Read first** FS 4.5, 4.6, 6.5, 9.3 (status mapping).
**Steps**
1. `UiText` (string resource with arguments, plural, or plain text; its cases are data classes, so tests compare them) and `AppError.toUiText()`. One friendly text per error, no exception text.
2. `StatusChip(RouteStatus)` and `StatusChip(PickStatus)`: icon and colours from `EasyPickTheme.status`, text from this module: open, in progress, partial, done.
3. `QuantityText(quantity)` with tabular figures and a full spoken description ("4 crates, 15 pieces").
4. `FilterSheet(filter, options, resultCount, onChange, onReset, onDismiss)` as in FS 5.10 "Proposed" and FS 6.6.
5. `FeedbackPlayer` interface with positive and negative feedback (tone and haptics), respecting the sounds setting.
6. Previews of each component in light and dark.
**Tests** Screenshot per component, light and dark, font scale 1.0 and 1.5. `AppError` mapping covers every case.
**Done when** The component catalogue function `ComponentCatalogue()` shows them all.

### P3-02 Routes
**Found while building P2-05** (handle and test in P3-02)
- At app start, reschedule `PENDING` submissions that have no work: the process can die between storing and scheduling.

Depends: P3-01, P1-06, P1-07. Skills: build-feature, write-tests. Tests: own.
**Goal** The picker sees all routes, finds one and claims it.
**Owns** `feature/routes/**`
**Read first** FS 5.7 (the "Rebuild rule" column is binding), 6.1 to 6.3, 6.5; DS 15.5 rows 1 to 3.
**Steps**
1. `RoutesContract.kt`. `@Immutable data class RouteItem(number: Int, name: String, nameArabic: String?, status: RouteStatus, lock: RouteLock, submission: SubmissionState?)`, where `submission` comes from `pendingSubmissions`. `RoutesDialog` is `ConfirmClaim(number)`, `AlreadyServed(number)` or `LockedByOther(number)`. State: `isLoading`, `routes: ImmutableList<RouteItem>`, `servedCount`, `servingCount`, `totalCount`, `query`, `filter`, `isRefreshing`, `error: AppError?`, `dialog: RoutesDialog?`, `claimingRoute: Int?`. Intents: `RouteClicked(number)`, `ClaimConfirmed(number)`, `DialogDismissed`, `SearchChanged(text)`, `FilterClicked`, `FilterChanged(filter)`, `RefreshRequested`, `RetryClicked`, and `LanguageChanged(arabic: Boolean)`, which the Route sends from the current locale so that search uses the shown names. Effects: `OpenProducts(number)`, `ShowMessage(message: UiText)`. The state keeps `error: AppError?`; the ViewModel turns an error into `UiText` only for the effect.
2. `RoutesViewModel` as in architecture 4: a private input flow holds query, filter, dialog and request progress; the pure function `routesState(...)` builds the state from `routes`, `pendingSubmissions` and that input. Search and filter use the domain functions of P1-04. Counts always use the full list.
3. Status refresh every 15 seconds while the state has a subscriber, doubled after a failure up to 2 minutes, reset after a success. Exactly one loop: it is one more input of the `combine` behind `state`, shared with `WhileSubscribed`, not a separate job.
   ```kotlin
   private val polling = flow {
       var wait = 15.seconds
       emit(Unit) // combine must not wait for the first refresh
       while (true) {
           delay(wait)
           wait = when (routeRepository.refreshStatuses()) {
               is Outcome.Success -> 15.seconds
               is Outcome.Failure -> minOf(wait * 2, 2.minutes)
           }
           emit(Unit)
       }
   }
   ```
4. Claim flow: a served route or one held by another device (`Route.access()`) shows its information dialog without a call; other routes ask for confirmation. Then set `claimingRoute`, call `claim`, then `refreshProducts`, then send `OpenProducts`. If `refreshProducts` fails, open anyway when `products(number).first()` is not empty (offline with a held route), else send the message. A `claim` failing with `ROUTE_LOCKED` or `ROUTE_ALREADY_SERVED` shows that dialog, any other failure the message. A double tap claims once.
5. `RoutesScreen`: curved header with the two counts, search field, filter button with a badge, list with stable keys, status chip per row, "Waiting to sync" label for pending routes, pull to refresh, offline banner over content, full-screen error with Retry only when the list is empty, empty state with its own text.
6. `RoutesNavigation.kt`: installs the entry for `RoutesKey`.
7. Previews: loading, content, filtered to nothing, empty, offline with content, error without content, each dialog.
**Tests**
- ViewModel: first load, refresh failure keeps the list, search on top of filter, counts with an active filter, claim success, both 409 cases, double tap, polling in virtual time (`MainDispatcherRule`, `state.test`, `advanceTimeBy` then `runCurrent`): no status call before 15 s, exactly one at 15 s with two collectors, after a failure the next at 30 s more, never more than 2 minutes apart, 15 s again after a success, none after the last collector left for 5 s, a route tapped while the list is filtered opens that route.
- Screenshot: each preview, light and dark, plus font scale 1.5 and Arabic layout direction.
- UI test: tap a route, confirm, the effect carries the right number.
**Done when** Bugs B1, B2, B3, B5, B6 and B7 each have a test named after the correct behaviour. Coverage of the module is at least 85 % lines without previews.

### P3-03 Freeze the pattern
Depends: P3-02. Skills: none. Tests: none. Run by: planner.
**Goal** The skills point to real, compiled code. Starts after the owner's look at the Routes screen.
**Owns** `$H/.claude/skills/{build-feature,build-data-layer,write-tests}/**`, `$H/.revamp/plan/05-features.md`
**Steps**
1. Replace each sample in those skills with a path into the merged code plus the 5 to 15 lines that matter.
2. Write down in `build-feature` every correction the reviewer asked for in P3-02, as a rule.
3. Check the wave 4 cards against the merged code and fix names that differ.
**Done when** Every sample in the skills exists in the repository.

### Demo check for wave 3
1. Routes shows 12 routes with status chips and both counts.
2. Search "140" and a filter narrow the list; the counts stay the same.
3. A served route, a route held by another device and a free route each react as in P3-02 step 4.
4. First launch in airplane mode shows the full-screen error with Retry, and Retry works once online. Later, a refresh in airplane mode keeps the list on screen under the offline banner.
