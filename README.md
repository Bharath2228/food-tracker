# Food Tracker

A small native Android app (Kotlin + Jetpack Compose) that logs food macros straight
into Health Connect, so Pixel's Health Connect ecosystem (and anything else reading
from it) picks them up.

## What's here

- **Custom log screen** (`ui/CustomLogScreen.kt`) — matches the screenshot this was
  built from: Energy / Fat / Protein / Carbs fields, an optional custom-food name and
  serving size, Cancel / Log buttons.
- **Paste from clipboard** — tap the paste icon in the top bar to parse text you copied
  from muse and auto-fill the form. See "Paste format" below.
- **Google Sheet sync** (`ui/SheetSyncScreen.kt`, `sheets/`) — if muse instead logs rows
  into a Google Sheet, tap the cloud-sync icon and pull to refresh to pull in any new
  rows, review them, and log each to Health Connect. See "Google Sheet sync" below.
- **Serving size** — Health Connect has no serving field, so it's saved in the entry's name,
  e.g. `Chicken Rice (350 gram)`.
- **Health Connect sync** (`HealthConnectManager.kt`) — on Log, writes a `NutritionRecord`
  to Health Connect (now including meal type and fiber/sugar/sodium when present).
  Requests `READ_NUTRITION` / `WRITE_NUTRITION` permission on first launch.
- **History screen** (`ui/HistoryScreen.kt`) — tap the history icon to see everything
  logged today, with delete.

## Requirements

- The **Health Connect** app installed from the Play Store (built into the OS on
  Android 14+, but still worth having updated).
- Android Studio (Ladybird/Koala or newer) to build and run.

## Building

Open the project folder in Android Studio and let it sync, or from the command line:

```powershell
.\gradlew.bat assembleDebug
```

## Paste format

Ask muse to give you food data as plain labeled lines, one field per line, in any order,
and paste that into the Custom log screen's paste icon:

```
Name: Chicken Rice
Serving: 350 g
Energy: 620 kcal
Fat: 18 g
Protein: 45 g
Carbs: 70 g
```

Any field can be omitted — e.g. for a "just log the macros" entry you can paste just:

```
Energy: 450 kcal
Fat: 12 g
Protein: 30 g
Carbs: 50 g
```

The parser (`FoodLogParser.kt`) is case-insensitive and understands a few synonyms
(`calories`/`kcal`/`cal` for Energy, `carb`/`carbohydrate(s)` for Carbs, `portion` for
Serving, etc.), so slightly different wording from muse still works.

## Google Sheet sync

If you've connected muse to a Google Sheet instead of (or in addition to) clipboard paste,
the app can read new rows from that sheet, let you review them, and log each to Health
Connect. It only ever **reads** the sheet — muse keeps writing to it however it already
does, through your own Google account.

### 1. Expected sheet layout

One row per food entry, with a header row naming these columns (any subset — only
Energy/Fat/Protein/Carbs are required, the rest are optional per row):

| Date | Time | Meal | Name | Serving | Energy (kcal) | Fat (g) | Protein (g) | Carbs (g) | Fiber (g) | Sugar (g) | Sodium (mg) |
|------|------|------|------|---------|----------------|---------|-------------|-----------|-----------|-----------|-------------|
| 2026-12-20 | 13:05 | Lunch | Chicken Rice | 350 g | 620 | 18 | 45 | 70 | 4 | 6 | 480 |

- **Date** as `yyyy-MM-dd` (e.g. `2026-12-20`), **Time** as 24-hour `H:mm` (e.g. `13:05`
  or `9:05`). If either is missing/unparseable the entry is logged at the moment you tap
  Log instead.
- **Meal** should be one of `Breakfast`, `Lunch`, `Dinner`, `Snack` (case-insensitive) if
  you want it recognized; anything else is logged as unspecified.
- Column headers are matched case-insensitively and tolerate a few variants (e.g. "Carbs",
  "Carbs (g)" and "Carbohydrates" all work) — see `sheets/SheetRowParser.kt` for the exact
  list if you want to use different wording with muse.
- The app remembers which rows it has logged by their content (stored on-device), so you can
  log rows in any order and clear or refill the sheet. Editing a row you already logged makes
  it show up for review again; logging it again adds a second entry.

### 2. Create the service account (one-time, ~5 minutes)

The app needs its own Google identity with read-only access to your sheet, separate from
your own account:

1. Go to [console.cloud.google.com](https://console.cloud.google.com/) and create a new
   project (or pick an existing one) — top-left project dropdown → **New Project**.
2. **APIs & Services → Library**, search **Google Sheets API**, click it, click **Enable**.
3. **APIs & Services → Credentials** (or **IAM & Admin → Service Accounts**) → **Create
   Service Account**. Give it any name, e.g. `food-tracker-reader`. You don't need to
   grant it any project role — click through and **Done**.
4. Open the new service account → **Keys** tab → **Add Key → Create new key → JSON** →
   this downloads a `.json` file. This file is a credential — treat it like a password,
   never commit it to git (the project's `.gitignore` already keeps it out if you drop it
   in the repo folder, but there's no need to — see step 6).
5. Open that downloaded file and find the `"client_email"` field, e.g.
   `food-tracker-reader@your-project.iam.gserviceaccount.com`.
6. Open your Google Sheet → **Share** → paste that email in → set its role to **Viewer**
   → untick "Notify people" (it's a service account, not an inbox) → **Share**.
7. In the app: tap the cloud-sync icon → the gear icon (Setup) → paste the *entire*
   contents of the downloaded JSON file into "Service account JSON key" → paste the
   spreadsheet ID (the long ID in the sheet's URL, between `/d/` and `/edit`) → set the
   sheet/tab name (bottom tab name, defaults to `Sheet1`) → **Save**.
8. Go back to the sync screen and pull down to refresh.

The JSON key and sheet ID are stored only in the app's encrypted on-device storage
(`androidx.security` `EncryptedSharedPreferences`) — never in source control, never sent
anywhere except Google's own token/Sheets endpoints.

## Project layout

```
app/src/main/java/com/bharath/foodtracker/
  MainActivity.kt             — nav host, Health Connect permission flow
  HealthConnectManager.kt     — permission state, write/read/delete nutrition records
  FoodLogParser.kt            — parses pasted "Label: value" text
  ui/CustomLogScreen.kt       — the main entry screen
  ui/HistoryScreen.kt         — today's logged entries
  ui/SheetSyncScreen.kt       — pull-to-refresh review of new sheet rows
  ui/SetupScreen.kt           — one-time Google Sheet connection setup
  ui/theme/                   — dark theme matching the screenshot
  sheets/ServiceAccountAuth.kt — JWT-bearer auth for the service account
  sheets/SheetsClient.kt      — minimal Sheets v4 REST client (read-only)
  sheets/SheetRowParser.kt    — maps sheet rows to structured entries
  sheets/SheetEntryMapper.kt  — maps a sheet row to a Health Connect FoodEntry
  sheets/SheetSyncConfig.kt   — encrypted on-device credential/config storage
  sheets/SheetSyncManager.kt  — fetch + filter rows not yet imported
  sheets/SheetImportTracking.kt — tells already-logged rows from new ones
```

## Status

Verified: `gradlew assembleDebug` builds a working debug APK (Kotlin 1.9.24, AGP 8.6.0,
Compose BOM 2024.11.00, Health Connect client 1.1.0-alpha12). Not yet installed/tested
on-device — install the debug APK, grant Health Connect permission, and (if using sheet
sync) complete the one-time setup above to try it end to end.
