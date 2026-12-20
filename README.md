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
- **Health Connect sync** (`HealthConnectManager.kt`) — on Log, writes a `NutritionRecord`
  to Health Connect. Requests `READ_NUTRITION` / `WRITE_NUTRITION` permission on first
  launch.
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

(The Gradle wrapper jar isn't checked in — Android Studio will offer to regenerate it
on first open, or run `gradle wrapper` once if you have Gradle installed.)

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

## Project layout

```
app/src/main/java/com/bharath/foodtracker/
  MainActivity.kt           — nav host, Health Connect permission flow
  HealthConnectManager.kt   — permission state, write/read/delete nutrition records
  FoodLogParser.kt          — parses pasted "Label: value" text
  ui/CustomLogScreen.kt     — the main entry screen
  ui/HistoryScreen.kt       — today's logged entries
  ui/theme/                 — dark theme matching the screenshot
```

## Status

Verified: `gradlew assembleDebug` builds a working debug APK (Kotlin 1.9.24, AGP 8.6.0,
Compose BOM 2024.11.00, Health Connect client 1.1.0-alpha12). Not yet installed/tested
on-device — install the debug APK and grant Health Connect permission to try it.
