# ShelfMind — Complete Button, Feature & Screen Audit Matrix

**App**: ShelfMind (`io.appfactory.shelfmind` [FOSS] / `com.shelfmind` [Play])  
**Stack**: Native Kotlin + Jetpack Compose + Material 3 + Room + DataStore + Glance + CameraX + WorkManager  
**Audit Date**: 2026-12-05  

---

## 1. Global Navigation, Overlays & Native Android Superpowers

| Screen / Surface | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Bottom Bar / Nav Rail | `Shelf` tab | Navigates to `ShelfScreen` | `ui/AppRoot.kt` | Verified |
| Bottom Bar / Nav Rail | `Add` tab | Navigates to `ScanScreen` | `ui/AppRoot.kt` | Verified |
| Bottom Bar / Nav Rail | `Chef` tab | Navigates to `ChefScreen` | `ui/AppRoot.kt` | Verified |
| Bottom Bar / Nav Rail | `Restock` tab | Navigates to `GroceryScreen` | `ui/AppRoot.kt` | Verified |
| Bottom Bar / Nav Rail | `Settings` tab | Navigates to `SettingsScreen` | `ui/AppRoot.kt` | Verified |
| Global Snackbar | `Undo` action | Restores just-consumed pantry item back to active shelf | `ui/AppRoot.kt`, `ShelfScreen.kt` | Verified |
| `ProPreviewSheet` | `Switch to Pro Preview` (Debug) | Enables `AppTier.PRO` via `EntitlementRepository` & closes sheet | `ui/AppRoot.kt` | Verified |
| `ProPreviewSheet` | `Not now` | Dismisses Pro preview modal sheet | `ui/AppRoot.kt` | Verified |
| `ProPreviewSheet` | `Compare plans & pricing` | Closes sheet and opens `SubscriptionScreen` | `ui/AppRoot.kt` | Verified |
| `SettingsLegalSheetContent` | `Done` | Dismisses Privacy / Terms / Licenses sheet | `ui/screens/SettingsLegalSheet.kt` | Verified |
| Glance Widget (`UseTodayWidget`) | Widget body | Launches `MainActivity` directly to `Shelf` tab | `platform/UseTodayWidget.kt` | Verified |
| Glance Widget (`UseTodayWidget`) | `+ Scan` pill | Launches `MainActivity` directly to `Add` (`SCAN`) tab | `platform/UseTodayWidget.kt` | Verified |
| App Shortcuts | `Scan food` / `Rescue Chef` | Opens `MainActivity` directly to `SCAN` or `CHEF` tab | `res/xml/shortcuts.xml` | Verified |
| Share Target (`ACTION_SEND`) | Image / Text share intent | Scans shared photo or parses shared expiry/receipt text | `MainActivity.kt`, `AppRoot.kt` | Verified |
| Notification Actions | `Mark Consumed` / `Move to Freezer +30d` / `Re-add` | Mutates Room DB in background & dismisses notification | `platform/NotificationActionReceiver.kt` | Verified |

---

## 2. Shelf Screen (`ui/screens/ShelfScreen.kt`)

| Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- |
| `Use today` StatCard | Toggles `FreshnessBucket.USE_TODAY` filter on item grid | `ShelfScreen.kt:270` | Verified |
| `Within 48h` StatCard | Toggles `FreshnessBucket.NEXT_48H` filter on item grid | `ShelfScreen.kt:278` | Verified |
| `This week` StatCard | Toggles `FreshnessBucket.THIS_WEEK` filter on item grid | `ShelfScreen.kt:286` | Verified |
| Search field (`Search your food or category`) | Live filters active items by name or category | `ShelfScreen.kt:249` | Verified |
| Zone chips (`All`, `Fridge`, `Freezer`, `Pantry`) | Filters shelf items by `StorageZone` | `ShelfScreen.kt:258` | Verified |
| `Add food` (empty first-run) | Navigates to `Add` (`SCAN`) tab | `ShelfScreen.kt:364` | Verified |
| `Load sample kitchen` (empty first-run) | Inserts 6 localized sample items across buckets & zones | `ShelfScreen.kt:367` | Verified |
| `Clear filters` (empty filtered) | Resets zone, bucket, and query filters | `ShelfScreen.kt:371` | Verified |
| `ItemCard` surface tap | Opens `ItemDetailSheet` modal bottom sheet for item | `ShelfScreen.kt:401` | Verified |
| `SwipeToConsume` gesture | Marks item consumed, adds to Restock list, shows Undo snackbar | `ShelfScreen.kt:216`, `FreshnessComponents.kt` | Verified |
| `Consume <name>` Check icon button | Marks item consumed, adds to Restock list, shows Undo snackbar | `ShelfScreen.kt:412` | Verified |
| `More for <name>` overflow menu | Opens dropdown (`Edit details`, `Move to Freezer +30d`, `Re-add to Restock`, `Delete`) | `ShelfScreen.kt:416` | Verified |
| Overflow -> `Edit details` | Opens `ItemDetailSheet` | `ShelfScreen.kt:479` | Verified |
| Overflow -> `Move to Freezer +30d` | Moves item to `FREEZER` & extends expiry by 30 days | `ShelfScreen.kt:487` | Verified |
| Overflow -> `Re-add to Restock` | Adds item to Restock list (deduplicated) | `ShelfScreen.kt:495` | Verified |
| Overflow -> `Delete` | Permanently deletes item from Room DB | `ShelfScreen.kt:503` | Verified |
| `Restore` (Recently finished) | Restores consumed item back to active shelf | `ShelfScreen.kt:524` | Verified |
| `ItemDetailSheet` -> `Name` field | Edits draft item name | `ShelfScreen.kt:557` | Verified |
| `ItemDetailSheet` -> Zone chips | Changes draft `StorageZone` | `ShelfScreen.kt:569` | Verified |
| `ItemDetailSheet` -> `-1d` / `+3d` / `+7d` chips | Adjusts draft expiry date | `ShelfScreen.kt:620` | Verified |
| `ItemDetailSheet` -> `-` / `+` quantity buttons | Decrements/increments quantity (1..99) | `ShelfScreen.kt:649` | Verified |
| `ItemDetailSheet` -> `Save changes` | Validates non-blank name, updates Room DB & widget | `ShelfScreen.kt:580` | Verified |
| `ItemDetailSheet` -> `Freezer +30d` | Moves item to Freezer +30d & closes sheet | `ShelfScreen.kt:591` | Verified |
| `ItemDetailSheet` -> `Consume` | Consumes item & closes sheet | `ShelfScreen.kt:594` | Verified |
| `ItemDetailSheet` -> `Delete item` | Deletes item & closes sheet | `ShelfScreen.kt:598` | Verified |

---

## 3. Scan / Add Food Screen (`ui/screens/ScanScreen.kt`, `ScannerComponents.kt`)

| Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- |
| `Live camera` / `Close camera` | Requests `CAMERA` permission if needed, opens/closes CameraX HUD | `ScannerComponents.kt:198` | Verified |
| `Photo` | Opens system image picker and runs barcode + expiry OCR | `ScannerComponents.kt:217` | Verified |
| `Pause camera` / `Resume camera` | Pauses/resumes CameraX frame analysis | `ScannerComponents.kt:293` | Verified |
| `Torch` IconToggleButton | Toggles camera flash torch | `ScannerComponents.kt:299` | Verified |
| Draft `Name` field | Updates item name, populates staple suggestions, estimates expiry | `ScanScreen.kt:185` | Verified |
| Staple suggestion chips | Applies staple name, zone, category & estimated expiry | `ScanScreen.kt:204` | Verified |
| Draft `ZoneChips` | Updates draft `StorageZone` and recalculates expiry | `ScanScreen.kt:212` | Verified |
| Expiry `-` / `+` IconButtons | Adjusts draft expiry by -1 / +1 day | `ScanScreen.kt:238` | Verified |
| Expiry `+3d`, `+7d`, `+14d`, `+30d` chips | Sets draft expiry to today + N days | `ScanScreen.kt:259` | Verified |
| Quantity `-` / `+` buttons | Adjusts draft quantity (1..99) | `ScanScreen.kt:278` | Verified |
| `Save to shelf` | Validates non-blank name, saves PantryItem & learns barcode | `ScanScreen.kt:223` | **Fixed** (localized error fallback) |
| Batch `Preview Pro` (Free) | Opens `ProPreviewSheet` | `ScanScreen.kt:296` | Verified |
| Batch `ZoneChips` (Pro) | Sets batch target `StorageZone` and re-estimates shelf lives | `ScanScreen.kt:312` | Verified |
| Batch haul preset chips (`Dairy Run`, `Produce Bag`, `Freezer Restock`) | Populates batch text & candidate chips | `ScanScreen.kt:316` | Verified |
| Batch text field | Parses comma/newline separated batch items live | `ScanScreen.kt:323` | Verified |
| Batch candidate `FilterChip`s | Toggles individual item inclusion before batch save | `ScanScreen.kt:336` | Verified |
| Batch `Scan photo` (Pro) | Opens image picker & extracts known staples via OCR | `ScanScreen.kt:354` | Verified |
| Batch `Add N items` (Pro) | Bulk inserts selected items into Room DB | `ScanScreen.kt:362` | **Fixed** (localized error fallback) |
| Receipt `Preview Pro` (Free) | Opens `ProPreviewSheet` | `ScanScreen.kt:375` | Verified |
| Receipt text field | Live parses receipt lines, quantities, and zones | `ScanScreen.kt:390` | Verified |
| Receipt `Demo receipt` (Pro) | Loads 7-item realistic grocery receipt | `ScanScreen.kt:398` | Verified |
| Receipt `Scan photo` (Pro) | Opens image picker & runs OCR receipt line parsing | `ScanScreen.kt:402` | Verified |
| Receipt line zone chip | Cycles line `StorageZone` and updates estimated shelf life | `ScanScreen.kt:438` | Verified |
| Receipt line remove `X` button | Removes line from receipt import preview | `ScanScreen.kt:443` | Verified |
| Receipt `Import N items` | Bulk inserts parsed receipt items into Room DB | `ScanScreen.kt:418` | **Fixed** (localized error fallback) |
| Demo barcode chips (`Whole Milk 6463`, etc.) | Looks up barcode & populates localized item name, zone, expiry | `ScanScreen.kt:140` | **Fixed** (localized demo item name) |
| Demo expiry chips (`EXP 03/15/2027`, etc.) | Parses date stamp and sets draft expiry + HUD lock | `ScanScreen.kt:149` | Verified |
| `Barcode number` field + `Look up` | Looks up barcode in personal memory / demo bench / unknown | `ScanScreen.kt:157` | Verified |

---

## 4. Rescue Chef Screen (`ui/screens/ChefScreen.kt`)

| Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- |
| `Preview Pro` (Free) | Opens `ProPreviewSheet` | `ChefScreen.kt:73` | Verified |
| Filter chips (`All`, `Quick <=15m`, `Vegetarian`, `One-Pan`) | Filters and recomposes localized rescue recipes | `ChefScreen.kt:107` | **Fixed** (recipes fully localized across 13 languages) |
| `Compose rescue recipes` | Ranks up to 3 localized zero-waste recipes prioritizing <=48h food | `ChefScreen.kt:84` | **Fixed** (localized titles, summaries, steps, substitutions) |
| `Cooked! Mark rescued items consumed` | Consumes used pantry items, moves to Restock list, refreshes plans | `ChefScreen.kt:185` | **Fixed** (localized confirmation & error fallback) |

---

## 5. Grocery / Restock Screen (`ui/screens/GroceryScreen.kt`)

| Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- |
| `Share restock list` IconButton | Opens Android share sheet with localized restock text | `GroceryScreen.kt:140` | **Fixed** (zone labels localized via `ExportCodec.groceryToText(context, ...)`) |
| `Add to list` field + `Add` button + `ZoneChips` | Adds deduplicated entry to Restock list | `GroceryScreen.kt:184` | Verified |
| Entry `Checkbox` | Marks/unmarks entry checked in Room DB | `GroceryScreen.kt:220` | Verified |
| Entry `Delete` IconButton | Deletes entry from Restock list | `GroceryScreen.kt:228` | Verified |
| Entry target zone `AssistChip` | Cycles target `StorageZone` before restocking | `GroceryScreen.kt:238` | Verified |
| Entry `Restock` button | Atomically removes from Restock & adds to Shelf with estimated expiry | `GroceryScreen.kt:246` | Verified |
| `Clear checked` button | Removes all checked items from Restock list | `GroceryScreen.kt:122` | Verified |

---

## 6. Settings, Auth & Subscription Screens (`SettingsScreen.kt`, `AuthScreen.kt`, `SubscriptionScreen.kt`)

| Screen | Control / Button | Expected Real Function | Source Location | Status |
| :--- | :--- | :--- | :--- | :--- |
| Settings | `Sign in or create account` (Play signed out) | Opens `AuthScreen` | `SettingsSections.kt:154` | Verified |
| Settings | `Sync now` / `Log out` / `Delete account` (Play signed in) | Syncs Firestore, opens sign-out dialog, or 2-step delete flow | `SettingsSections.kt:196` | Verified |
| Settings | `Manage plan & compare features` | Opens `SubscriptionScreen` | `SettingsSections.kt:343` | Verified |
| Settings | `Theme` chips (`System`, `Light`, `Dark`) | Switches & persists `AppThemeMode` | `SettingsSections.kt:415` | Verified |
| Settings | `Default storage zone` chips (`Fridge`, `Freezer`, `Pantry`) | Switches & persists default zone for new items | `SettingsSections.kt:426` | Verified |
| Settings | `Daily expiry alerts` Switch | Toggles WorkManager alert schedule & requests `POST_NOTIFICATIONS` | `SettingsSections.kt:435` | Verified |
| Settings | `Alert hour` `-` / `+` Steppers | Cycles alert hour (0..23) & reschedules WorkManager | `SettingsSections.kt:444` | Verified |
| Settings | `Warn ahead` `-` / `+` Steppers | Adjusts lead days (0..14) | `SettingsSections.kt:450` | Verified |
| Settings | `Send preview notification` | Posts interactive expiry alert or prompts permission snackbar | `SettingsSections.kt:456` | Verified |
| Settings | `Dynamic color` / `Haptics` Switches | Toggles dynamic palette & haptic feedback | `SettingsSections.kt:462` | Verified |
| Settings | `Language` card -> `LanguagePickerDialog` (14 options + `Cancel`) | Applies per-app locale across all 13 languages | `SettingsSections.kt:367`, `SettingsScreen.kt:347` | Verified |
| Settings | `Export JSON` / `Export CSV` / `Import JSON / CSV` | Launches SAF `CreateDocument` / `OpenDocument` backup flows | `SettingsScreen.kt:498` | Verified |
| Settings | `N barcodes` -> `LearnedBarcodesSheet` -> `Forget <name>` | Opens learned barcodes sheet & deletes entries | `SettingsScreen.kt:512` | Verified |
| Settings | `Clear temporary cache` -> Confirm dialog | Clears `cacheDir` while preserving DB | `SettingsScreen.kt:462` | Verified |
| Settings | `Privacy Policy` / `Terms of Service` / `Open-Source Licenses` | Opens localized legal modal bottom sheets | `SettingsScreen.kt:468`, `SettingsSections.kt:504` | Verified |
| Settings | `Rate ShelfMind` / `Share ShelfMind` / `Send feedback` | Opens store/share/mailto intents with safe fallback snackbar | `SettingsSections.kt:486` | Verified |
| Settings | `Developer & Preview` header + `Pro Preview` Switch | Expands panel & toggles Free <-> Pro preview tier | `SettingsSections.kt:531` | Verified |
| Auth | `Back` / `Continue offline` / `Continue without account` | Closes `AuthScreen` | `AuthScreen.kt:162,184` | Verified |
| Auth | `Sign in` / `Create account` chips | Toggles auth mode | `AuthScreen.kt:275` | Verified |
| Auth | `Continue with Google` / `Verify with Google` | Runs Credential Manager / Play preview auth | `AuthScreen.kt:127` | Verified |
| Auth | `Show/Hide password` IconButton + `Forgot password?` + Submit | Toggles mask, sends reset email, validates & submits form | `AuthScreen.kt:355,369,416` | Verified |
| Subscription | `Back` IconButton | Closes `SubscriptionScreen` | `SubscriptionScreen.kt:141` | Verified |
| Subscription | Plan Radio cards (`Monthly`, `Yearly`, `Lifetime`, Play) | Selects `BillingPlan` | `SubscriptionScreen.kt:275` | Verified |
| Subscription | Primary CTA + `Restore purchases` + `Manage on Play` + Legal links | Triggers upgrade/restore/Play link/legal sheets | `SubscriptionScreen.kt:362,382,392,418` | Verified |
