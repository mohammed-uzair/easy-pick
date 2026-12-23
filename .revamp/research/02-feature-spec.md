# 02 - Feature spec of the 2022 app (presentation side)

Purpose: everything an implementer needs to rebuild each screen in Compose + Material 3 without opening the old code.
Source: read-only study of commit `737aff2`. No build, test or app run was done. Every "crash" or "bug" below comes from reading the code. Points marked **(not run)** depend on runtime behaviour.

Contents
1. How to use this file
2. Product in one page
3. Navigation map
4. App shell and shared UI pieces
5. Screens (5.1 Launch to 5.13 Ticket)
6. Shared rules: search, filter, sort, quantities, statuses
7. Voice
8. Barcode
9. Design tokens (old values and proposed Material 3 values)
10. Visual design from the mockups
11. Localisation
12. Assets
13. Manifest, permissions, platform workarounds
14. Data facts the UI depends on
15. Portfolio advice: keep, simplify, drop
16. Brand and secrets clean-up
17. Bug index
18. Open decisions for the owner

---

## 1. How to use this file

Path shorthand:

| Short | Real path |
|---|---|
| `EP/` | `easy_pick/src/main/java/com/*/easypick/` |
| `RES/` | `easy_pick/src/main/res/` |
| `ML/` | `machine_learning/src/main/java/com/*/machine_learning/` |

Labels:
- **KEEP**: rebuild with the same behaviour.
- **FIX**: rebuild, but with the corrected behaviour written next to it.
- **DROP**: do not rebuild.
- `string_key` in code style is a key in `RES/values/strings.xml`. The English text follows in quotes.
- "Proposed" marks my advice. Everything else describes the old app.

Rule for implementers: when the old behaviour and a FIX note disagree, follow the FIX note.

---

## 2. Product in one page

Warehouse picking app. A picker prepares goods for delivery trucks.

1. The picker sees all delivery **routes** of a depot for one sales date.
2. The picker taps a route and confirms. The app asks the server whether the route is free. If it is, the route is marked **Serving** so nobody else takes it.
3. The app shows the **products** to load for that route.
4. For each product the picker enters **crates** and **pieces**. The app converts extra pieces to crates using **UPC** (units per crate), marks the product **Picked** and jumps to the next one.
5. The picker taps Save. The route becomes **Served** and the app returns to the route list.
6. Statistics show how many paper sheets were saved, because the old process used printed lists.

Vocabulary:

| Term | Meaning |
|---|---|
| Route | Delivery route: number, description, groups, status |
| Product / Item | Article to pick: number, description, UPC, stock figures |
| Truck stock (TS in the mockup) | Already on the truck, text `"crates/pieces"` |
| Fresh load (FL) | To be added today, text `"crates/pieces"` |
| Total stock (TLS) | Text `"crates/pieces"`. The app overwrites it with the picked quantity |
| UPC | Units per crate (integer). Not the barcode standard |
| Depot code, sales date, route group | Sent with every request as headers `depot-code`, `sales-date`, `route-preference` |
| IPNC / Non IPNC | Product categories. The code does not explain the abbreviation |
| Customer | Group flag for customer-specific routes or products |

---

## 3. Navigation map

File: `RES/navigation/navigation_application_graph.xml`. One activity, one graph, start = Launch.

```
Launch ──first run──> OnBoarding ──result true──> (back to Launch, which moves on)
Launch ──no network config──> NetworkConfiguration ──> DataConfiguration ──> Home
Launch ──no data config─────> DataConfiguration ──> Home
Launch ──all configured─────> Home
Home ──> Routes | DataConfiguration | Statistics | NetworkConfiguration | Settings | Exit
Routes ──> Filter(source=1, model) ──result Filters──> Routes
Routes ──> BarcodeScanner (separate activity) ──result text──> Routes
Routes ──> Products(routeNumber) ──result (routeNumber, Picked)──> Routes
Products ──> Filter(source=2, model) ──result Filters──> Products
Products ──> ProductDetails(position) dialog
Settings ──> Ticket
Login: declared, but nothing navigates to it
```

### 3.1 Destinations and arguments

| Destination | Arguments (type, default) | Result it returns |
|---|---|---|
| launchScreen | none | none |
| onBoardingScreen | none | `IS_ON_BOARDING_COMPLETED: Boolean` |
| loginScreen | none | none (unreachable) |
| networkConfigurationScreen | none | none |
| dataConfigurationScreen | none | none |
| homeScreen | none | none |
| routeSelectionScreen | none | none |
| productListScreen | `Selected_Route_Number: Int = 0` | `ROUTE_PROCESSED: Pair<Int, ProductStatus>` |
| productDetailsDialog | `SelectedProductPosition: Int = 0` | none, talks through the shared ViewModel |
| filterScreen | `Filter_Source: Int = 0` (1 = Routes, 2 = Products, `EP/utils/FilterScreenSource.kt:9-10`), `Filter_Model: Filters? = null` | `FILTER_MODEL: Filters` |
| statisticsScreen, settingsScreen, ticketScreen | none | none |

Results are written to the previous back stack entry's `SavedStateHandle`. Keys are in `EP/utils/BundleKeys.kt`.

### 3.2 Back stack facts
- Launch to Home has no `popUpTo`, so Back on Home returns to Launch. **FIX:** remove Launch from the back stack.
- NetworkConfiguration to Home and DataConfiguration to Home clear the whole graph. **KEEP** for first-run setup. **FIX** for edits started from Home: just go back.
- Declared but unused actions: Network to Login, Products to Routes.
- Every fragment change slides 400 ms horizontally (`anim_screen_slide_*` in `*_ui`).

### 3.3 Proposed destinations
| Key | Arguments | Notes |
|---|---|---|
| Welcome | none | Launch + onboarding in one flow, shown once |
| Home | none | |
| Routes | none | |
| RouteFilter | none | Bottom sheet. State lives in the Routes state holder |
| Products | routeNumber | |
| ProductFilter | none | Bottom sheet |
| PickItem | routeNumber, productNumber | **Never pass a list position** (see bug B4) |
| Scanner | purpose: Route or Product | Returns text once |
| Statistics, Settings, Ticket | none | |

Results must be delivered **once**. The old app used sticky observers and shows the same success alert again (bugs B2, B9).

---

## 4. App shell and shared UI pieces

### 4.1 Shell
- `EP/MainActivity.kt` hosts toolbar + full-screen state view + nav host (`RES/layout/fragment_container.xml`).
- It forces night mode on for the whole app (`MainActivity.kt:36`), whatever theme the user picked. **DROP.**
- It hides the system navigation bar with immersive-sticky flags (`:56`). **DROP**, use edge-to-edge.
- Toolbar is hidden on Launch and OnBoarding. Up = Back.
- Screen titles:

| Screen | Key | Text |
|---|---|---|
| Home | `title_home` | Home |
| Routes | `title_route_selection` | Routes |
| Products | `title_products_list` | "Products - {routeNumber}" (built in code, `EP/views/screens/ProductListScreen.kt:106`) |
| Filter | `title_filter_routes` / `title_filter_products` | Routes Filter / Products Filter |
| Statistics | `title_statistics` | Statistics |
| Settings | `title_settings` | Settings |
| Ticket | `title_ticket_generation` | File Ticket |
| Data configuration | `title_data_configuration` | Data Configuration |
| Network configuration | `title_network_configuration` | Network Configuration |

### 4.2 Curved header
Every screen has a coloured header with a curved bottom edge (`ic_other_screens_background.xml`, stretched). Height as a share of the screen:

| Launch | Home | Network, Data, Login | State view | Statistics | Routes, Products | Ticket | Filter | Alert dialog |
|---|---|---|---|---|---|---|---|---|
| 80% | 40% | 50% | 20% | 30% | 25% | 20% | 10% | 50% of the dialog |

Proposed: one `CurvedHeader(heightFraction, content)` composable drawn with a `Shape`. It is the visual signature of the app, so **KEEP** it.

### 4.3 Entrance motion
| Name | Effect | Duration, delay |
|---|---|---|
| `anim_top_to_bottom` | from -150 px, fade in. Headers and titles | 650, 300 ms |
| `anim_bottom_to_top` | from 100% below, fade in. Fields, buttons, lists | 650, 300 ms |
| `anim_left_to_right`, `anim_right_to_left` | 150 px horizontal, fade in. Home tiles | 650, 300 ms |
| `anim_card_bottom_to_top`, `anim_card_top_to_bottom` | card open and close. Statistics chart | 700, 300 ms |
| `anim_item` | list row scales 0 to 1 and fades in | 700 ms |
| `anim_item_status` | status dot slides from the start side, fades in | 700, 200 ms |
| `anim_item_focused`, `anim_item_defocused` | highlight slides in from the end | 500 ms |
| `anim_product_details_enter`, `_exit` | dialog slides up and down | 300 ms |

RTL versions are in `RES/anim-ldrtl`. Compose handles direction when `start`/`end` are used. Proposed: shorter motion (200-400 ms), skipped when the system animator scale is 0. Do not animate each row on every scroll.

### 4.4 Alert dialog
`EP/views/utils/alert_dialog/AppAlertDialog.kt`, `AlertDialogExtension.kt`, `RES/layout/dialog_alert.xml`.
- Content: curved header, Lottie (default `anim_tick_panda`), title 20sp bold, message 14sp max 5 lines, filled positive button, optional text buttons (negative, neutral).
- Defaults: `alert_default_title` "Alert", `alert_default_message` "Could not find anything", `alert_button_ok` "OK".
- Not cancellable by back or outside tap. Button listeners are lost when the activity is recreated.
- **FIX:** model the dialog as UI state, render with `AlertDialog`, allow dismiss for information dialogs. Use a success illustration only for success. The old default shows a happy panda for errors too.

### 4.5 Full-screen state view
`EP/extensions/ViewStateAlertExtensions.kt`, `RES/layout/screen_view_state_alert.xml`. It hides toolbar and content.

| State | Lottie | Title | Message | Button |
|---|---|---|---|---|
| Loading | `anim_loading` | `loading_title` "Please wait" | screen text or `loading` | none |
| Error | `anim_error` | `error` "Error" | raw exception message | OK = back, plus negative tone |
| No data | `anim_no_data_available` | "Error" (wrong) | screen text | OK = back |

**FIX:** keep the top bar visible, add a **Retry** button for errors, use an "empty" title for no data, never show raw exception text.

### 4.6 Progress and tones
- `EP/views/utils/progress/AppProgressDialog.kt`: deprecated `ProgressDialog`, not cancellable. **FIX:** inline progress in the button or row.
- `EP/utils/AlertTones.kt`: positive `TONE_PROP_ACK`, negative `TONE_SUP_ERROR`, 100 ms, music stream. Useful for pickers who do not look at the screen. **KEEP** as an injected `FeedbackPlayer`, add haptics and an on/off setting.

### 4.7 Analytics events
`app_open` (`AndroidApplication.kt:43`), `activity_started` (`lifecycle_handlers/ActivityLifecycleHandler.kt:42`), `route_selected` with `route_number` (`EP/adapters/RoutesAdapter.kt:227`), `product_detail_dialog` with item id and name (`EP/views/screens/ProductDetailsDialog.kt:125`).

---

## 5. Screens

### 5.1 Launch
Files: `EP/views/screens/LaunchScreen.kt`, `RES/layout/screen_launch.xml`, `EP/view_models/LaunchViewModel.kt`.
Purpose: brand screen and router. Entry: app start. It is a normal screen, not a system splash screen.

| Element | Content |
|---|---|
| App name | `BuildConfig.APP_NAME` "Easy Pick", 50sp bold |
| Tagline | `app_description` "Picking Products Made Easy", 15sp italic, 70% alpha |
| Version | "D-1.0.0 D" for debug, "R-1.0.0" for release (`EP/views/utils/binding_adapters/AppVersionNameAdapter.kt`). The uat build shows no prefix because line 18 compares "UAT" with "uat" |
| Animation | Lottie `anim_launch`, loops |
| Employee code | Always empty, only a preview text exists |
| Footer | `made_with` + `love` + `from` + brand name |
| Button | `button_launch` "Launch" |

The screen stays on while visible.

Launch tap (`LaunchScreen.kt:75-97`):
1. Onboarding not completed: open OnBoarding.
2. No network configuration: open NetworkConfiguration.
3. No data configuration: open DataConfiguration.
4. Otherwise: open Home.

Bugs: the onboarding result is sticky, so returning to Launch moves forward again by itself (`:84-88`). B9.

**Verdict: simplify.** Use the platform splash screen API, then a one-time Welcome flow. Move the version text to Settings.

### 5.2 OnBoarding
Files: `OnBoardingScreen.kt`, `EP/views/utils/on_boarding/OnBoardingData.kt`, `RES/layout/item_on_boarding.xml`.
Horizontal pager with 5 pages. Each page: image, title 24sp bold green, message.

| # | Title key and text | Message key and text | Image |
|---|---|---|---|
| 1 | `on_boarding_title_custom_filter` Custom Filters | `on_boarding_message_custom_filter` "Search exactly what you need with custom filters in no time" | `ic_on_boarding_filter` |
| 2 | `on_boarding_title_barcode_scanning` Barcode Scanning | `..._barcode_scanning` "Baked in barcode scanner to scan any products right away" | Lottie `anim_barcode_scan` |
| 3 | `on_boarding_title_statistics` Statistics | `..._statistics` "See the statistics of papers saved along the way" | `ic_on_boarding_stats` |
| 4 | `on_boarding_title_save_papers` Green Earth | `..._save_papers` "Make our planet green again, by saving tons of physical papers" | `ic_on_boarding_green_earth` |
| 5 | `on_boarding_title_voice_search` Voice Search | `..._voice_search` "Search with voice support" | `ic_on_boarding_voice` |

- `alert_button_done` "Done" shows only on page 5. It stores "completed", returns `true` and goes back.
- No page indicator, Skip or Next button. `alert_button_next` exists but is unused.

**Verdict: KEEP, FIX.** Add indicator, Skip and Next. Page 2 promises product scanning, which the old app does not have, so build it (section 8). Rewrite the page 4 slogan in neutral words.

### 5.3 Login (unreachable)
Files: `LoginScreen.kt`, `RES/layout/screen_login.xml`.
- Nothing navigates here. It would crash: it inflates the data configuration layout into the login binding (`LoginScreen.kt:30`), and its click listener is commented out (`:53-55`).
- Intended layout: `user_greeting` "Hello,", `login` "Log In!" or the user name, photo, `user_name`, `password`, `not_same_user` "Not the same user ?" + `logout` in red, `button_login`.
- No authentication exists. `setUserLoggedIn` has no callers.

**Verdict: DROP.** A fake login adds nothing to a portfolio.

### 5.4 Home
Files: `HomeScreen.kt`, `RES/layout/screen_home.xml`, empty `HomeViewModel`.
Curved header 40% with Lottie `anim_home_screen`, then a 2 x 3 grid with 1dp dividers.

| Start column | End column |
|---|---|
| `title_route_selection` Routes, `ic_route` | `title_network_configuration` Network Configuration, `ic_network_configuration` |
| `title_data_configuration` Data Configuration, `ic_data_configuration` | `title_settings` Settings, `ic_settings` or `ic_settings_alert` |
| `title_statistics` Statistics, `ic_statistics` | `title_exit` Exit, `ic_exit` (red) |

- Start tiles enter from the start side, end tiles from the end side.
- Exit opens the system home screen, finishes the activity and kills the process (`EP/utils/Util.kt:16-24`).
- The alert icon should show when an update is stored. It never shows, because updates are never saved (section 14).

**Verdict: redesign.** DROP Exit. Move both configuration tiles into Settings. Proposed Home: today's depot and date, progress of served routes, a large "Continue route 712" card if one is being served, then shortcuts to Routes and Statistics.

### 5.5 Network configuration
Files: `NetworkConfigurationScreen.kt`, `NetworkConfigurationViewModel.kt`, `RES/layout/screen_network_configuration.xml`.
Header 50% with Lottie `anim_network`. Fields `server_ip` "Server IP" and `server_port` "Server Port" (icon `ic_server`). Button `button_save`.

| Check on Save | Result |
|---|---|
| IP or port blank | Alert `alert_ip_port_empty` "Server IP or Server port cannot be empty" |
| IP is not four numbers 0-255 (`Util.kt:29-53`) | Alert `alert_invalid_ip_format` |
| Valid | Save. If no data configuration: open it. Else: Home |

The port is not range-checked.

Bugs:
- ViewModel defaults "0" and "8080" are replaced by empty text on first run (`NetworkConfigurationViewModel.kt:22-30`).
- The custom text field ignores the XML length limits (IP unlimited, port 9 digits).
- `RES/xml/network_security_config.xml` allows plain HTTP only for one fixed address. Any other IP fails on Android 9 and later.
- `EP/utils/RegexMaskTextWatcher.kt` is unused.

**Verdict: DROP as a mandatory step.** A reviewer must be able to open the app and pick a route without a server. If a remote source stays, use one "Server URL" field in Settings, HTTPS only.

### 5.6 Data configuration
Files: `DataConfigurationScreen.kt`, `DataConfigurationViewModel.kt`, `RES/layout/screen_data_configuration.xml`.
Header 50% with Lottie `anim_data_configuration_day` (Light) or `_night` (Dark, Night).

| Field | Details |
|---|---|
| `sales_date` "Sales Date" | Not editable, tap opens a date picker. Helper `sales_days_variance` "+- 2 Days". Icon `ic_calendar` |
| `dept_code` "Depot Code" | Digits only, icon `ic_depot` |
| `route_group` "Route Group" | Dropdown, icon `ic_route`. Values from `route_product_type_preferences`: No Preference (default), Bakery, Poultry, Dairy, IPNC, Non IPNC |
| `button_save` | Save. If no network configuration: open it. Else: Home |

Bugs:
- Month is stored 0-based, so the saved date is one month early (`DataConfigurationScreen.kt:89`).
- A saved date comes back as a raw millisecond number in the field (`ApplicationRepositoryImplementation.kt:76-85`, `DataConfigurationViewModel.kt:33-35`). Saving again fails to parse it and stores 0.
- The ±2 day rule is only a hint. `validateData()` always returns true (`DataConfigurationViewModel.kt:66`). `DateUtil.validateSalesDate` (`:116`) exists but is unused.
- English display text is stored as the dropdown value.

**FIX rules for the rebuild:**
- Sales date: `LocalDate`, default today, allowed range today minus 2 to today plus 2, other days disabled in the picker.
- Depot code: required, 1 to 6 digits.
- Route group: store an enum, show a translated label.
- Show errors under the field, not in an alert.

**Verdict: KEEP** as a "Work setup" section in Settings, prefilled with demo values.

### 5.7 Routes
Files: `RouteSelectionScreen.kt`, `EP/adapters/RoutesAdapter.kt`, `RouteSelectionViewModel.kt`, `RES/layout/screen_route_selection.xml`, `item_route.xml`, `RES/menu/menu_routes_screen.xml`.

**Header (25%).** `route_serviced` "Served" + count, `route_serving` "Serving" + count. Labels 30sp bold, numbers 50sp bold. An "F" marks an active filter.

**Row.** Status dot (15sdp) overlapping the top-start corner of a card. Card is rounded on the start side only and touches the end edge. Content: number, dash, description, both 18sp bold, one line.

**Actions.** `menu_title_search` opens a search field with barcode and microphone icons. `menu_title_filter` opens Filter.

**States**

| State | Trigger | UI |
|---|---|---|
| Loading | ViewModel init | `fetching_routes` "Fetching all routes, please wait…" |
| Error | exception | exception message or "Error Occurred" |
| Empty | empty list | `no_data_available_routes` |
| Content | list | counts, list, first row focused after 500 ms, status polling starts (every 3 s) |

**Tap on a row**

| Route status | Behaviour |
|---|---|
| Served | Alert `alert_title_route_served` "Route Served" / `alert_message_route_served` "This route has already been served, please select a different route" |
| NotServed, PartialServed, Serving | Confirm `alert_title_serve_route` "Serve Route" / `alert_message_route_serve` "Are you sure you want to serve this route ?" with Yes and NO |

After Yes:
1. `getRouteStatus(routeNumber)` with progress `progress_fetching_route_status`.
2. Accessible: log `route_selected`, call `updateRouteStatus(routeNumber, Serving)` without waiting, open Products.
3. Not accessible: negative tone, alert `alert_title_route_not_accessible` / `alert_message_route_not_accessible` "Only the owner who started this route can reopen this route. Please select a different route".
4. Request failed: negative tone, alert "Server Error, {message}".

**Voice.** Microphone opens the system speech dialog. Text containing "start serving" plus digits starts that route **without** the confirm dialog. Any other text goes into the search field.
**Barcode.** Scanned text goes into the search field and filters the list.
**Return from Products after Save.** Positive tone and alert "Route Served" / `alert_message_route_served_updated` "Hurray, you have done an excellent job. The route has been served successfully." with `anim_tick`.

**Bugs**

| Id | Problem | Where | Rebuild rule |
|---|---|---|---|
| B1 | Opens the wrong route. The Yes button reads an adapter-wide `binding`, which is the last row created, not the tapped one | `RoutesAdapter.kt:38,44,132` | Event carries `routeNumber` |
| B2 | "Route Served" alert can appear again, the result stays in the saved state | `RouteSelectionScreen.kt:157-172` | Deliver the result once |
| B3 | Counts are always 0, the counting code is commented out | `RouteSelectionViewModel.kt:99-106` | Served = Served, Serving = Serving. Count the full list, not the filtered one |
| B5 | Progress dialog stays open after an error and cannot be closed | `RoutesAdapter.kt:173-190` | Loading is part of the state |
| B6 | Status updates refresh the wrong row when the list is filtered | `RouteSelectionScreen.kt:299-317` | Keys + state |
| B7 | Every return to the screen starts one more endless polling loop | `RouteSelectionScreen.kt:338` | One flow, active only while the screen is started |
| B8 | "start serving" without a number crashes (`NumberFormatException` is not caught) | `RouteSelectionScreen.kt:109-113` | Parse with `toIntOrNull`, show a hint |
| | Highlight compares a route number with a list position | `RoutesAdapter.kt:72` | Highlight by route number |
| | "F" marker never shows, it only has a preview text | `screen_route_selection.xml` | Badge on the filter icon |
| | Selected position is a global variable | `RoutesAdapter.kt:35` | DROP |
| | Loading never ends for an empty list | `WebRoutesDataSourceImplementation.kt:21` | Always emit |

**Verdict: KEEP, core screen.** Proposed: search field always visible, filter chips under it, row with status chip (icon + text), pull to refresh.

### 5.8 Products
Files: `ProductListScreen.kt`, `EP/adapters/ProductsAdapter.kt`, `ProductListViewModel.kt` (scoped to the activity), `RES/layout/screen_product.xml`, `item_product.xml`, `RES/menu/menu_product_screen.xml`.

**Header.** `total_items` "Items" + total, `items_picked` "Picked" + count. Same sizes as Routes. "F" marker when filtered (works here).
**Row.** Status dot (22sdp), number 18sp bold, description 16sp, second line with three values and **no labels**: truck stock, fresh load, total stock. The mockup has labels TS, FL, TLS.
**Actions.** Search (`hint_search_product` "Search Product"), Filter, Save (`ic_save`).

| State | UI |
|---|---|
| Loading | `fetching_products` "Fetching all products" |
| Error | exception message |
| Empty | `no_data_available_products` |
| Content | counts and list, first row focused |

**Actions in detail**

| Action | Behaviour |
|---|---|
| Tap row | Opens ProductDetails with the row position |
| Submit search with exactly one result | Opens that product |
| Save | Hides the icon, sends **all** products with `updateRouteData(route, products)`, progress `progress_saving_route_details`. Success: result `(route, Picked)` and go back. Error: alert with `anim_error`, icon returns |
| Back | Confirm `alert_confirm_exit` "Are you sure you want to exit & discard changes", buttons Discard and Cancel. Discard calls `discardChanges(route)` and goes back |

Save does not check whether everything was picked.

**Bugs**

| Id | Problem | Where | Rebuild rule |
|---|---|---|---|
| B10 | Crash on first open: the initial `null` of the update flow is force-unwrapped **(not run)** | `ProductListScreen.kt:153-157` | Immutable list in state |
| B11 | Returning from Filter downloads the list again. Picks and the filter are lost | `ProductListScreen.kt:111` | Load once per route, keep picks in a local store |
| B12 | The ViewModel is shared by the activity, so data of the previous route leaks into the next | `ProductListScreen.kt`, `ProductDetailsDialog.kt:39` | State per route |
| B13 | "Picked" does not change after picking | `ProductListViewModel.kt:58-64` is not called | Derive from the list |
| B14 | Discard runs in an unsupervised scope without error handling, so a network failure crashes the app | `ProductListViewModel.kt:92-96` | Application scope + result handling |
| | Search blocks the on-screen keyboard, its barcode icon does nothing | `EP/extensions/SearchViewExtension.kt:33-34` | Normal search field, working scanner |
| | 200 ms "hide progress" hack | `ProductListScreen.kt:119-123` | DROP |
| | Highlight flow, `calculateDialogOffset`, `ProductItemChangeListener`, shared-element transform: no effect | several | DROP |

**Verdict: KEEP, core screen.** Proposed: linear progress "57 of 63 picked", labelled stock values, picks saved locally at once, Save becomes "Finish route". If items are open, the confirm dialog says how many, and the route becomes PartialServed.

### 5.9 Product details (pick dialog)
Files: `ProductDetailsDialog.kt`, `RES/layout/dialog_product_detail.xml`, `business/src/main/java/com/*/business/CratesPieces.kt`.
Card at the bottom, full width, rounded top corners, slides up in 300 ms.

| Area | Content |
|---|---|
| Start strip, 20% width, filled with the status colour | Number (18sp), UPC value (16sp), label `upc` "UPC" (10sp), all white |
| Top line | Description, 16sp bold |
| Inputs | Crates (`ic_crate`), pieces (`ic_piece`). Pieces has focus, its text is selected |
| Bottom line | Truck stock (`ic_container_truck`), fresh load (`ic_crate`), 14sp |

**It is controlled only by keyboard. There is no Save button on screen.**

| Key | In crates | In pieces |
|---|---|---|
| Enter | Empty becomes 0, focus moves to pieces | Empty becomes 0, confirm the pick |
| Arrow down | Next product, nothing saved | same |
| Arrow up | Previous product. At the first one the dialog closes | same |

**Confirm the pick** (`:202-231`):
1. Convert crates and pieces (section 6.4).
2. Status = Picked, `totalStock = "crates/pieces"`.
3. Positive tone.
4. Show the next product. After the last one, close.

**Bugs**

| Id | Problem | Where | Rebuild rule |
|---|---|---|---|
| B4 | Opens the wrong product when the list is filtered or searched. The position belongs to the filtered list, but the dialog reads the full list | `ProductDetailsDialog.kt:88,117` | Pass `productNumber`. "Next" follows the visible order |
| | Reopening shows 0/0, entered values are never stored | `editedCrates`, `editedPieces` are never written | Show the saved quantity |
| | PartiallyPicked is never set | whole app | See the proposed rule |
| | Picks exist only in memory until Save | | Local store |

**Proposed rules:**
- Modal bottom sheet with crates and pieces steppers, a primary "Confirm and next" button, "Skip" and "Previous".
- Keep the full keyboard flow (Enter, arrow keys) for hardware keyboards and scanners. It is the most special part of the app.
- Live preview: "4 crates, 15 pieces = 175 units".
- Status after confirm, compared with the fresh load quantity: 0 = NotPicked, less = PartiallyPicked, equal or more = Picked. **This is a new rule**, the old app marks everything as Picked.

**Verdict: KEEP, the showcase feature.**

### 5.10 Filter
Files: `FilterScreen.kt`, `FilterViewModel.kt`, `RES/layout/screen_filter.xml`. One screen for routes and products.

| Group | Controls |
|---|---|
| Top | Radio `no_filter` "No Filter" |
| `sort_in` "Sort In" | Radios `ascending`, `descending` |
| `with` "With" | Radios `route_number`, `route_description`, `status_not_served` (route labels are also shown for products) |
| `filter_by` "Filter By" | Switch `all`, then `dairy`, `poultry`, `bakery` |
| | Switch `all`, then `ipnc`, `non_ipnc` |
| Bottom | Switches `customer_only`, `allow_multiple_filters`, `persist_filters` |

Rules in the old code (`FilterScreen.kt:110-173`):
- No Filter on: everything else off.
- Any other option on: No Filter off.
- Nothing on: No Filter turns itself on.
- Direction chosen without a field: Number is selected.
- Field chosen without a direction: Ascending is selected.
- "All" switches its children on or off. Children do not update "All".
- The previous model is restored after a 300 ms delay (`:85-89`).
- **There is no Apply button.** The result is returned when the user goes back.

Bug: Persist Filters does nothing (`FilterViewModel.kt:92-98`).

**Proposed:** bottom sheet with Sort (field + direction), Category chips, Type chips, "Customer only" switch, buttons "Reset" and "Show 12 results". Use product labels for products. Drop "All" (nothing selected = all) and "Allow Multiple Filters" (section 6.2). Always remember the last filter per list.

### 5.11 Statistics
Files: `StatisticsScreen.kt`, `StatisticsViewModel.kt`, `RES/layout/screen_statistics.xml`.
- Header 30%: Lottie `anim_chart`, total 40sp bold with thousands separators, label `sheets_of_papers_saved` "Sheets of paper saved".
- Field `date_range` "Date Range" shows `dd/MM/yy - dd/MM/yy`, helper "30 Days" (fixed text). Tap opens a date range picker.
- Line chart in a card that slides up: smooth curve, line width 4, no points, 4 date labels `dd/MM/yyyy`, no grid, drag and zoom.
- Default range: last 30 days. Request: `getStatistics(1, from, to)`, depot fixed to 1.
- States: loading, error. An empty text exists (`no_data_available_statistics`) but is not used.

Bugs:
- B15: the earliest selectable day is "now", so no past day can be chosen (`business/src/main/java/com/*/business/utils/Util.kt:7`).
- Tapping the total blocks the main thread for 500 ms to replay the animation (`StatisticsScreen.kt:107`).
- Bar and pie charts are empty functions (`:222-224`).
- Dates are stored as `Float`, which cannot hold a millisecond timestamp exactly (error up to about a minute).

**Verdict: KEEP.** Draw the chart in Compose, with quick ranges (7, 30, 90 days, custom), a tap marker, an empty state and a text summary for screen readers. The mockup also shows a ring "60% More Green" and tabs Monthly, Daily, Yearly, which were never built.

### 5.12 Settings and app update
Files: `SettingsScreen.kt`, `RES/xml/app_settings_preferences.xml`, `EP/common/AppUpdateFlow.kt`.

| Section | Item | Behaviour |
|---|---|---|
| `general` | `app_theme` | Light, Dark, Night. Default light |
| | `app_language` | 15 languages. Default english |
| `network_and_data` | `app_database` "Data Source" | Private (private server) or Cloud |
| `optimisation` | `app_ticket_generation` "Generate Ticket" | Opens Ticket |
| `features` | `app_voice_commands` | Switch, "Enable voice commands, reduces battery life" |
| `application` | `app_update` | Manual check. Up to date: alert `app_up_to_date` with `update_success`. Failure: no feedback |

Every change recreates the activity and leaves Settings (`SettingsScreen.kt:66-70`).

Bugs:
- Before Settings is opened for the first time, the data source is empty and the app uses Cloud. Opening Settings stores "Private" and silently changes the backend.
- `AppDataSourceType.kt:19` compares class names, which breaks when release builds are minified.

App update flow, for information only: the server sends an `app-update` JSON header with any response (`WebService.kt:93-104`). Force = no "Later". Mandatory = "Later" can be tapped three times, then it disappears (counter must be greater than 2, `AppUpdateFlow.kt:39,125`). "Update" opens an APK file that nothing ever downloads (`AppUpdateFlow.kt:253-279`). A normal optional update shows no "Later" button in a dialog that cannot be closed (`:192`).

**Verdict:** KEEP theme, language and ticket entry. Apply changes without leaving the screen. Add dynamic colour (off by default), sounds, work setup, about and licences. **DROP** the update flow, the install permission and the data source switch (or keep "Demo data / Remote" for debug builds only).

### 5.13 Ticket
Files: `TicketScreen.kt`, `TicketViewModel.kt`, `RES/layout/screen_self_ticket_generator.xml`.

| Element | Details |
|---|---|
| Heading | `ticket_description` "Describe your thought" |
| Type radios | `ticket_bug` (default), `ticket_crash`, `ticket_ui_fix`, `ticket_enhancement` "Feature" |
| Text | `ticket_detail` "Elaborated feedback", multiline |
| `ticket_button_proof` "Attach Proof" | Toast "You can select a maximum of 6 files", then the system file picker with multi-select |
| File list | "1. name." per line |
| `button_send` "Send" | see below |

- More than 6 files: alert `alert_message_maximum_file_count_reached`, only the first 6 are kept.
- Picker cancelled: alert `alert_selected_data_null_message` "No file is selected".
- Send with blank text: alert `alert_ticket_no_description`.
- Send: progress `loading_upload_files`. Success: alert `alert_upload_ticket_title` "Ticket Created" + number, OK goes back. Failure: alert `alert_ticket_upload_failed_title`.
- Ticket number: `ddMMyyyyHHmmss` + a random number.

Bugs:
- Type and description are never stored (`FirebaseTicketDataSourceImplementation.kt:38`). Uploads are not awaited, so success is always reported.
- Video type is misspelled `"video//*"` (`EP/utils/MimeTypes.kt:7`).
- Each Send adds one more observer (`TicketScreen.kt:98`).

**Verdict: simplify.** Form with chips, text field with counter, photo picker with thumbnails (max 6), saved locally, with a "My tickets" list. No alert when the picker is cancelled.

---

## 6. Shared rules

### 6.1 Search (`EP/utils/FilterFunnel.kt:273-281`)
Old: matches when the number contains the text or the description contains it. Routes ignore upper and lower case, products do not. It searches the English description even when a translation is shown. Search ignores the active filter. Text starting with "%" is treated as a filter command.

**Rule:** trim, ignore case for both lists, match number or the displayed description, apply search **on top of** the active filter. No special characters.

### 6.2 Filter (`FilterFunnel.kt:32-106, 119-188`)
Old: selected groups are combined with OR. "Allow Multiple Filters" changes this to AND over all groups, so Dairy + Bakery matches only an item in both groups.

**Rule (proposed):** OR inside a facet, AND between facets.
- Category facet: Bakery, Poultry, Dairy.
- Type facet: IPNC, NonIPNC.
- Customer only: one more condition.
- Nothing selected in a facet = no restriction.

### 6.3 Sort (`FilterFunnel.kt:109-113, 191-195`)
| Old problem | Where |
|---|---|
| B16: choosing only a sort for products gives an **empty list** | no `shouldFilter()` guard in `:119-199` |
| Product sorting does nothing, it uses the loop variable | `:192-194` |
| Status sort is inverted, "not served" ends up last when ascending | `:112` |

**Rule:** sort keys Number, Description, Status. Status order ascending: open, partial, in progress, done. Ties are sorted by number.

### 6.4 Crates and pieces (`CratesPieces.kt:6-18`)
```
if (upc == 0) return all zeros
crates' = crates + pieces / upc      // integer division
pieces' = pieces % upc
units   = crates' * upc + pieces'
```

Test cases:

| crates | pieces | upc | result crates | pieces | units |
|---|---|---|---|---|---|
| 2 | 95 | 40 | 4 | 15 | 175 |
| 0 | 40 | 40 | 1 | 0 | 40 |
| 3 | 0 | 12 | 3 | 0 | 36 |
| 0 | 0 | 24 | 0 | 0 | 0 |
| 5 | 7 | 0 | 0 | 0 | 0 (old behaviour) |

**FIX:** UPC 0 silently deletes the input. Treat it as invalid product data: keep the pieces and show a warning. Reject negative numbers. Store quantities as integers, not as `"4/15"` text.

### 6.5 Statuses (`EP/views/utils/binding_adapters/StatusBindingAdapters.kt`)

| Route | Product | Old colour | Proposed meaning and look |
|---|---|---|---|
| NotServed | NotPicked | green | Open: neutral, outlined circle |
| Serving | (none) | blue | In progress: tertiary, play icon |
| PartialServed | PartiallyPicked | pink | Partial: warning, half circle |
| Served | Picked | red | Done: primary green, check icon |

Old colours mean "green = free to take, red = closed". New readers expect the opposite. Always show an icon and text as well, never colour alone.

### 6.6 Filter model
`data/src/main/java/com/*/data/easy_pick_models/filter/Filters.kt` has 16 booleans, so many invalid combinations are possible. **Proposed:**

```kotlin
data class ListFilter(
    val sortField: SortField = SortField.Number,
    val descending: Boolean = false,
    val categories: Set<Category> = emptySet(),
    val types: Set<ProductType> = emptySet(),
    val customerOnly: Boolean = false,
)
```

Put search, filter, sort and conversion in pure Kotlin with unit tests.

---

## 7. Voice

Two separate features exist.

### 7.1 Push-to-talk in the route search
Works through the system speech dialog (section 5.7). **KEEP**, for routes and products. Proposed commands: "start serving 712" opens the confirm dialog for that route, anything else is a search text. Hide the microphone when the device has no speech service.

### 7.2 Always-on voice commands (`EP/voice/`)
Listens all the time while the app is open and the switch is on. Wake word "phantom". Only the first result is read, spaces are removed.

| Command | Result |
|---|---|
| "theme" + light, dark or night | Changes the theme and recreates the activity |
| "halloween" | Shows a toast |
| "move" + data configuration, network configuration or back | Navigates |
| "move" + route | Opens Network Configuration by mistake (`use_cases/NavigateScreen.kt:58-63`) |
| "move" + setting | Only a toast, "not supported" |
| "pick", "filter", "update", "search" | **Crash**, `TODO()` (`VoiceCommandsManager.kt:36-47,70-73`) |
| "serve route" | Can never match, because spaces are removed (`:69`) |

More problems: microphone permission is never requested, so it loops through errors (`VoiceRecognitionServer.kt:127-129`). It mutes alarm, ring and notification sounds while listening (`:149-169`). After pause it reuses a destroyed recogniser.

**Verdict: DROP 7.2.**

---

## 8. Barcode

Files: `ML/LiveBarcodeScanningActivity.kt`, `ML/barcodedetection/*`, `ML/camera/*`. Adapted from Google's ML Kit showcase sample (package `com.google.mlkit.md`). Check its licence header before keeping any file. Better: write it new.

Old flow:
1. Opens from the barcode icon in the route search.
2. Camera1 preview, ML Kit reads all formats.
3. Takes the first barcode that covers the centre of the frame. Frame = 80% x 45% of the screen.
4. Too small (under 50% of the frame width): "Move closer to search". Nothing found: "Point your camera at a barcode".
5. Found: returns the raw text in the extra `"BarcodeResult"` and closes.
6. Buttons: close, torch.

Bugs:
- B17: camera permission is never requested, so the first start is likely to crash **(not run)**. The helper in `ML/Utils.kt:53` is unused.
- Not connected to products, although onboarding says so.
- `machine_learning/{animator,drawable,layout,values,values-v21,xml}` next to `src` are dead copies. Object detection and Volley dependencies are unused.

**Rebuild (KEEP, showcase):**
- CameraX + ML Kit barcode, own Compose overlay.
- Permission flow: explain, ask, link to system settings when denied.
- Limit the formats (EAN-13, EAN-8, Code 128, QR).
- Routes: scan opens the confirm dialog when exactly one route matches, else fills the search.
- Products: scan opens the pick sheet of that product. Unknown code: message and negative tone. This needs a new `barcode` field on Product.
- Hide the detector behind an interface so tests can feed text.

---

## 9. Design tokens

### 9.1 Old colours (`RES/values/themes.xml`, `theme_colors.xml`)
Light = normal. Dark = slate header with a **light** body. Night = true dark.

| Role | Light | Dark | Night |
|---|---|---|---|
| Accent, button | #59AB61 | #59AB61 | #59AB61 |
| Status bar | #59AB61 | #3C4053 | #202020 |
| Toolbar, navigation bar | #F2F2F2 | #3C4053 | #202020 |
| Toolbar title, icons | #59AB61 | #FAFAFA | #E2E2E2 |
| Header | #F2F2F2 | #3C4053 | #202020 |
| Body | #FAFAFA | #FAFAFA | #000000 |
| Title | #59AB61 | #FAFAFA | #E2E2E2 |
| Subtitle | #808183 | #FAFAFA | #E1E1E1 |
| Text | #3C4053 | #3C4053 | #E1E1E1 |
| Home icons | #59AB61 | #59AB61 | #E2E2E2 |
| Home dividers | #59AB61 | #59AB61 | #E1E1E1 |
| List background | #E4E4E4 | #E4E4E4 | #000000 |
| List header background | #E4E4E4 | #4A4F66 | #000000 |
| List header title | #3C4053 | #FAFAFA | #FAFAFA |
| List item | #F2F2F2 | #F2F2F2 | #131313 |
| List divider | #59AB61 | #59AB61 | #000000 |
| Date picker primary | #59AB61 | #3C4053 | #202020 |

Status: green #59AB61, blue #6C63FF, red #D55D39, pink #FFBDC7.

### 9.2 Contrast of the old colours (WCAG, computed)
Normal text needs 4.5, large text and icons need 3.0.

| Pair | Ratio | Result |
|---|---|---|
| White on green button | 2.83 | fails |
| Green title on light header | 2.53 | fails |
| Subtitle on light body | 3.74 | fails for normal text |
| White on red strip | 3.85 | fails for small text |
| White on pink strip | 1.57 | fails |
| Pink dot on light item | 1.40 | fails |
| Text on light body | 9.81 | passes |
| Night text on item | 14.21 | passes |

So #59AB61 cannot be the light `primary` with white text. Keep it as the brand colour for illustrations and the launcher icon.

### 9.3 Proposed Material 3 colours
Hand-picked from the old hues. All text pairs below were computed and pass 4.5. Two themes only. Dark uses the old Night surfaces.

| Token | Light | Dark |
|---|---|---|
| primary / onPrimary | #2E6B38 / #FFFFFF | #8CD494 / #00390F |
| primaryContainer / on | #C8EBCB / #0B3314 | #1F5229 / #C8EBCB |
| secondary / on | #3C4053 / #FFFFFF | #C3C6DA / #2C3043 |
| secondaryContainer / on | #DFE1EE / #22263A | #3C4053 / #DFE1EE |
| tertiary / on | #544BD1 / #FFFFFF | #C5C0FF / #2A21A0 |
| tertiaryContainer / on | #E4E1FF / #1B1464 | #3F36B8 / #E4E1FF |
| error / on | #B3261E / #FFFFFF | #F2B8B5 / #601410 |
| errorContainer / on | #F9DEDC / #410E0B | #8C1D18 / #F9DEDC |
| background, surface / onSurface | #FAFAFA / #23273A | #121212 / #E1E1E1 |
| surfaceContainerLow | #F2F2F2 | #1A1A1A |
| surfaceContainer | #ECECEC | #202020 |
| surfaceContainerHigh | #E4E4E4 | #2A2A2A |
| onSurfaceVariant | #5A5D6B | #B9BBC6 |
| outline | #757885 | #8E909C |
| outlineVariant | #C9CBD3 | #44464F |
| warning / on (custom) | #7A5200 / #FFFFFF | #F5BE58 / #432C00 |
| warningContainer / on (custom) | #FFE0A8 / #291800 | #5F4100 / #FFE0A8 |

`warning` is not part of Material 3. Provide it, and the status colours, through a small extended colour object in a composition local.

Status mapping: Open = surfaceContainerHigh / onSurfaceVariant, In progress = tertiaryContainer, Partial = warningContainer, Done = primaryContainer.

### 9.4 Type
The old app has no custom font. `sdp` sizes grow with screen width.

| Old use | Old size | Proposed M3 role |
|---|---|---|
| App name, big counts | 50sp bold | displayMedium (45) |
| Statistics total | 40sp bold | displaySmall (36) |
| Count labels, greeting | 30sp bold | headlineMedium (28) |
| Onboarding title | 24sp bold | headlineSmall (24) |
| Dialog title | 20sp bold | titleLarge (22) |
| Row number, button | 18sp bold | titleMedium (16) |
| Row description | 16sp | bodyLarge (16) |
| Body | 15sp | bodyLarge (16) |
| Dialog message, stock | 14sp | bodyMedium (14) |
| UPC label | 10sp | labelSmall (11) |

Use tabular figures for counts and quantities so numbers do not jump.

### 9.5 Shape, spacing, elevation

| Old | Value | Proposed |
|---|---|---|
| Fields, list cards | 8sdp | small, 8dp |
| Dialogs | 12sdp | extraLarge, 28dp (M3 default) |
| Bottom card | 15sdp top corners | extraLarge top, 28dp |
| Primary button | 32sdp (pill) | full |
| Search field | 4dp | full |
| Normal spacing | 16dp | scale 4, 8, 12, 16, 24, 32 |
| Row card | start corners only, touches the end edge | KEEP as a custom shape, or a normal card |
| Button elevation | 8sdp | none, filled button |

Touch targets at least 48dp. Pickers may wear gloves, so 56dp for rows and steppers.

### 9.6 Custom field `The custom `EditText``
Types: alphanumeric, number, amount, quantity and positive versions. Only alphanumeric and positive number are used. It overrides length limits from the layout. **DROP.** Use a text field with a digit-only input transformation and a max length.

---

## 10. Visual design from the mockups

Folders: `assets/light_theme/screen1..13.png`, `assets/night_theme/screen1..11.png` (1080 x 1920). All 24 images were viewed. Light 10 and 11 look the same.
**They are design mockups, not screenshots of the app.** They show things the code does not have.

| File (light / night) | Shows |
|---|---|
| 1 / 1 | Data configuration: desert landscape with a white truck, cut by the curve. Three pill fields, green Save pill |
| 2 / 2 | Home: worker leaning on a trolley with violet crates. 2 x 3 grid of outline icons, thin green dividers, red Exit cross |
| 3 / 3 | Filter Items. Light 3 is the **Dark** theme (slate header, light body) |
| 4 / none | Filter Items, light |
| 5 / 4 | Items: "63 Items", "Picked 57", table with columns Item #, Description, TS, FL, TLS |
| 6 / 5 | Launch: "EASY PICK", worker with green and slate boxes, large green wave, employee code 702, "Made with ❤ from (brand)", LAUNCH pill |
| 7 / 6 | Network configuration: slate world map with green links |
| 8 / 7 | Filter Routes |
| 9 / 8 | Routes: "Serviced 129", "67 Serving", table with coloured dots |
| 10, 11 / 9 | Statistics: "120,000", ring "60% More Green", tabs Monthly, Daily, Yearly, line chart Jan to Dec |
| 12 / 10 | Login: "Welcome Back, {name}", portrait photo |
| 13 / 11 | Login: "Hello, Log In!", portrait photo |

Look and feel to carry over:
- Light grey page, large curved header, one strong green, slate text.
- Flat vector people, boxes and trucks in green, slate and violet.
- Very large numbers next to small labels, slightly offset from each other.
- Pill fields with a thin green outline, pill buttons with a soft shadow.
- Thin outline icons.
- Night: near-black page, white titles, green icons.

Differences between mockups and code:

| Mockup | Code |
|---|---|
| Lists are tables with column headers | Lists are cards without labels |
| Filter has TC and Non TC, check boxes | No TC, switches |
| Ring and Monthly, Daily, Yearly tabs | Date range field, no ring |
| Login with photo | Login not reachable |

Do not reuse the mockups in the new README: they contain old branding, a portrait photo of unknown origin and names of real shops and places. Take new screenshots.

**Launcher icon** (`easy_pick/src/main/ic_launcher-playstore.png`): black letters "E P" on #59AB61, with the worker and trolley inside the E. No company logo, so it can stay. Add a monochrome layer for themed icons.

---

## 11. Localisation

- English plus 14: Arabic, Bangla, Filipino, Hindi, Indonesian, Kannada, Malayalam, Nepali, Pashto, Sinhala, Tamil, Telugu, Urdu, Vietnamese. The README says 16, the code has 15.
- Counted by script: 170 strings, 143 translatable. Each language has the same **54** keys, so **89 are missing**: all alerts, onboarding, settings titles, ticket texts.
- The translations look like machine output. The old brand name is translated as an ordinary word in most files, Arabic `general` is the military rank, Arabic `filter_by` says "status not served".
- Language is applied by wrapping the context (`EP/common/LanguageSetup.kt`). Typo at `:40`.
- RTL: `supportsRtl`, mirrored drawables and animations exist for Arabic, Pashto, Urdu.
- Route and product descriptions are translated on the device with ML Kit, one by one, with English as fallback (`common/.../OnDeviceTextTranslation.kt`). It downloads a model at every app start using a test sentence (`:25`). From memory, to be checked in the docs: Malayalam, Nepali, Pashto and Sinhala are not supported.
- Unused strings: `app_data_source_private`, `app_data_source_cloud`, `error_could_not_load_navigaton`, `nothing_found`, `alert_error_fetching_app_update`, `no_data_available_statistics`, `ticket_feedback`, `alert_button_next`.

**Proposed:** English, Arabic, Urdu, Hindi, **all complete** and checked by a person who reads them. Use the per-app language API. Use plurals for counts and the user's locale for numbers and dates. Make on-device translation of descriptions optional and late in the plan.

---

## 12. Assets

All 14 Lottie files in `RES/raw` are used.

| File | Used in | Notes |
|---|---|---|
| `anim_launch` | Launch | |
| `anim_home_screen` | Home | Worker and trolley, fits the brand |
| `anim_network` | Network, Login | |
| `anim_data_configuration_day` | Data configuration | 1.0 MB, 563 layers |
| `anim_data_configuration_night` | Data configuration | 1.8 MB, 1018 layers |
| `anim_barcode_scan` | OnBoarding | |
| `anim_chart` | Statistics | |
| `anim_loading`, `anim_error`, `anim_no_data_available` | State view | |
| `anim_tick` | Route served alert | |
| `anim_tick_panda` | Default alert | Not serious enough for errors |
| `anim_update_available`, `update_success` | App update | Drop with the feature |

- **Licences are unknown** for all of them. The owner must confirm the source, or they are replaced.
- Drop the two data configuration files, they are very heavy to draw.
- Drawables: only `ic_not_found` is unused. `test.xml` and `sample.xml` are in use but badly named. Replace general icons with Material Symbols. Keep the domain icons: crate, piece, truck, depot, route.

---

## 13. Manifest, permissions, platform workarounds

| Permission | Needed in the rebuild |
|---|---|
| INTERNET, ACCESS_NETWORK_STATE | Yes |
| CAMERA | Yes, runtime request |
| RECORD_AUDIO | No, the system speech dialog does not need it |
| READ / WRITE_EXTERNAL_STORAGE | No, use the photo picker |
| REQUEST_INSTALL_PACKAGES | No, risky for store review |
| WAKE_LOCK | No |

- **The old app never asks for any runtime permission.**
- MainActivity: portrait only, `singleInstance`, `adjustNothing`, no `android:exported` (required from target SDK 31).
- FileProvider shares the whole external storage. Drop it.
- No services or receivers.
- Camera feature must be `required="false"`.
- Old levels: minSdk 23, compile and target 29.
- Workarounds that can go: font scale fix (`LanguageSetup.kt:114`), old mute branch, `DigitsKeyListener` check, forced night mode, immersive flags.
- Large screens: warehouse tablets are likely. Plan a list and detail layout for wide windows (Products + pick panel).

---

## 14. Data facts the UI depends on

| Model | Fields |
|---|---|
| Route | number, description, translatedDescription, group list, routeStatus |
| Product | number, description, translatedDescription, truckStock, freshLoad, totalStock (all three text), group list, upc, productStatus, editedCrates, editedPieces |
| RouteAccessibility | number, status, isAccessible |
| Statistics | numberOfPhysicalPapersSaved, list of (date, papersSaved) |
| Group | Bakery, Poultry, Dairy, IPNC, NonIPNC, Customer |

Endpoints: GET `routes`, `routesStatus`, `routeStatus?routeNumber`, `products?routeNumber`, `statistics?fromDate&toDate`, `appUpdate`. POST `updateRouteStatus`, `updateRouteData`, `discardChanges`, each with `?routeNumber`.

**Neither old data source works for a reviewer:**
- "Private" needs a private server on a local network.
- "Cloud" always returns empty lists because the mapping is commented out. Save reports success without writing.
- App updates are never saved, the JSON code is commented out (`SharedPreferenceDataSourceImplementation.kt:52-60,94-105`).

**So the rebuild needs a local, seeded data source as the default.** Suggested content:
- 40 routes and 25 to 60 products per route, invented names, all groups and all statuses.
- One route "served by someone else" to show the not-accessible dialog.
- One empty route, one route that fails on the first try, to show empty and retry states.
- 12 months of statistics.
- One product with a very long name.
- Every product has a barcode that can be printed for the demo.

`easy_pick/sampledata/*.json` are two identical files with an old schema and real place names. Do not reuse them.

---

## 15. Portfolio advice

| Feature | Advice | Reason |
|---|---|---|
| Pick flow with crates and pieces | **Showcase** | Real domain logic, keyboard and scanner speed, easy to test |
| Routes with live status and ownership check | **Showcase** | Concurrency, polling, clear state handling |
| Barcode for routes and products | **Showcase** | CameraX, permissions, a good demo |
| Offline-first storage of picks | **Showcase, new** | The old app loses picks. This is the best "before and after" story |
| Statistics chart in Compose | **Showcase** | Custom drawing, accessibility |
| Search, filter, sort | **Keep** | Pure functions with full unit tests |
| Design system with tokens | **Keep** | Curved header, status chip, count display |
| Languages with RTL | **Simplify** | 4 complete languages beat 15 partial ones |
| Themes | **Simplify** | Light and dark, optional dynamic colour |
| Onboarding | **Simplify** | Fewer pages, with Skip |
| Ticket | **Simplify** | Useful form example, late phase |
| Voice search | **Simplify** | Push-to-talk only |
| Setup screens | **Simplify** | One section in Settings, demo values |
| Login, Exit tile, wake word, self-update, network setup step, data source switch, bar and pie stubs | **Drop** | Broken, risky or without value |

Suggested build order for the UI: design system, Routes, Products, Pick sheet, Filter, Home, Settings, Statistics, Scanner, Onboarding, Ticket.

---

## 16. Brand and secrets clean-up

The new app takes no brand name, logo, package name, code name or mockup from the old one. Use "Easy Pick" and `com.mohammeduzair.easypick`. No key, password or config file is committed.

---

## 17. Bug index

| Id | Bug | Section |
|---|---|---|
| B1 | Wrong route opens after Yes | 5.7 |
| B2 | "Route Served" alert repeats | 5.7 |
| B3 | Served and Serving counts always 0 | 5.7 |
| B4 | Wrong product opens when filtered | 5.9 |
| B5 | Progress dialog never closes after an error | 5.7 |
| B6 | Wrong row refreshed when filtered | 5.7 |
| B7 | Polling loops pile up | 5.7 |
| B8 | Voice command without number crashes | 5.7 |
| B9 | Launch moves forward by itself | 5.1 |
| B10 | Products crash on first open (not run) | 5.8 |
| B11 | Picks and filter lost after Filter | 5.8 |
| B12 | Data leaks between routes | 5.8 |
| B13 | Picked count not updated | 5.8 |
| B14 | Discard can crash without network | 5.8 |
| B15 | No past date selectable in Statistics | 5.11 |
| B16 | Sorting products empties the list | 6.3 |
| B17 | Camera permission never requested | 8 |

Each one is a good candidate for a unit or UI test in the rebuild.

---

## 18. Open decisions for the owner

1. App name and application id (working name: Easy Pick).
2. Status colours: change to green = done (proposed), or keep green = free.
3. New rule for PartiallyPicked and PartialServed (5.8, 5.9).
4. Languages: English, Arabic, Urdu, Hindi, or another set. Who checks the texts?
5. Source and licence of the Lottie files.
6. Is a remote backend needed at all, or is seeded local data enough?
