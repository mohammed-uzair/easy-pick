# What the app does

The behaviour that must stay true. A ticket that changes it changes this page in the same pull request. Terms: a **route** is a delivery tour, a **product** on it is loaded in **crates** and loose **pieces**, a **pick** is the amount loaded, **serving** a route means this device has claimed it.

## Rules
**Quantity** (`Quantity.normalised`): pieces beyond a full crate become crates: with 12 per crate, 2 crates and 15 pieces are 3 crates and 3 pieces. Negative amounts are rejected. With 0 or fewer units per crate nothing is converted and any amount counts as picked.

**Pick status**, against the target `freshLoad`: 0 picked is not picked, less than the target is partly picked, the target or more is picked.

**Route status after a submit**: everything picked gives served, something open gives partly served, nothing picked is refused.

**Who may open a route**: a served one nobody; one held by another device nobody; free, partly served or held by this device: yes, after a confirmation.

**Filter and search**: options inside one group are OR, groups are AND. Search works on top of the filter, trims, ignores case, matches the number or the shown name, and understands Arabic digits. Counts always use the full list. Sort: number, description, or status (open, partly done, in progress, done); ties by number.

**Shown name**: the Arabic name when the app language is Arabic and there is one, else the default name (`displayedName`).

**Digits**: one digit set per screen, that of the app language.

## Screens
| Screen | What must hold |
|---|---|
| Onboarding | 4 pages, once, before anything else. A link that arrives meanwhile waits |
| Home | Depot and date, progress of served routes, "Continue route" when this device holds one, counts of waiting and failed submissions, shortcuts |
| Routes | List with both counts, search, filter (remembered), scan, voice. Statuses are asked for every 15 s while visible, doubling to 2 min after failures. A tap asks before claiming; a double tap claims once |
| Products | Truck, fresh and total per row, progress, search (submitting with one result opens it), filter, scan. An unknown barcode gives a message and the negative tone |
| Pick sheet | Follows the order of the visible list. Pieces has the focus with its text selected; Enter goes from crates to pieces to confirm, arrow keys change the product without saving. Closes after the last product. Locked while the route's submission is waiting |
| Statistics | 7, 30 (default) or 90 days or custom, at most 366 days. Loads again when shown again; the old chart stays until new data is there |
| Settings | Depot (1 to 6 digits), sales date (today and 2 days around it), route group, theme, language, sounds, analytics consent, about, licences, component catalogue |
| Tickets | Type, text up to 1000 characters, up to 6 pictures, no storage permission. Input survives rotation and process death; a failure keeps it |

**Finish a route**: nothing picked shows an information dialog; open products ask "finish anyway"; then submit and go back with one message. Leaving with unsent picks asks: keep, discard, cancel. A failed submission offers "Try again" and "Discard".

**Scan on the routes screen**: exactly one match opens the claim dialog, else the text goes into the search. **Voice** is push-to-talk: "start serving" and a number (also in Arabic) opens the claim dialog, without a number it shows a hint, anything else is a search.

**Links**: `easypick://routes`, `easypick://routes/{number}`, `easypick://statistics`, `easypick://settings`, `easypick://report`. A link only offers to claim a route, it never claims.

**Wide screens**: navigation rail instead of the bottom bar, product list and pick sheet side by side.

**Offline**: a list that was loaded stays, with a banner. A first start without network shows a full-screen error with Retry. Picking and finishing work offline; the route shows "waiting to sync".

## Analytics
Only the events in `core/analytics/src/main/kotlin/com/mohammeduzair/easypick/core/analytics/AnalyticsEvent.kt`: never typed text, never data about a person. Nothing leaves the device before consent, which is off by default in every build type; withdrawing it stops all trackers at once. The experiment `pick_fill_target` shows a button that fills in the target.
