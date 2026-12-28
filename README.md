# LiftLog

LiftLog is an Android app for lifting with your gym buddies. It tracks every set and rep, shows how your strength and body change over time, awards points and ranks for consistent training, and helps you eat for your goal with a food log and a rule-based coach.

**[Full feature guide → docs/FEATURES.md](docs/FEATURES.md)**

## Features at a glance

| Area | What you get |
|---|---|
| **Train** | 8 body-part focus cards, 300+ illustrated exercises, goal-based plans, routines, a guided workout with rest timer and next-set suggestions |
| **Food** | Daily calorie and macro targets, meal logging (search, barcode, quick add, Filipino staples), coach tips and a weekly check-in |
| **Progress** | Points and ranks, strength trends and estimated maxes, body weight trend, BMI and waist-to-height, workout history |
| **Profile** | Goal, body measurements, units, rest timer, weekly goal, appearance (light / dark / system) |

Everything is stored on the phone. An account isn't needed, and the app works offline once the exercise catalog has loaded.

## Requirements

- Android 8.0 (API 26) or newer, targeting API 35
- Android Studio (or the Android SDK) with JDK 17
- A Supabase project hosting the exercise catalog (optional for building; without it, the app shows an offline state and you can still create custom exercises)

## Getting started

1. Clone the repository.
2. Create `local.properties` in the project root (it is git-ignored) with your SDK path and Supabase details:

   ```properties
   sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk
   SUPABASE_URL=https://your-project.supabase.co
   SUPABASE_ANON_KEY=your-anon-key
   ```

   Only the public anon key goes in the app. Never put a service role key here.
3. Build and run the tests:

   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```

   The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.
4. Install it on a device with USB debugging on:

   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```

### Loading the exercise catalog

The SQL schema lives in `supabase/migrations/`. The catalog importer in `tools/import_exercises/` uploads exercises, illustrations and avatars. It reads the service role key from your local environment and never from the repo. See [tools/import_exercises/README.md](tools/import_exercises/README.md).

## Tech stack

- Kotlin 2.2, Jetpack Compose (Material 3), Navigation Compose
- Hilt for dependency injection
- Room (database version 7, with schema exports in `app/schemas/`) and DataStore for settings
- Ktor client and kotlinx-serialization for Supabase and Open Food Facts
- Coil 3 for images, Vico for charts
- Google code scanner (ML Kit) for barcodes, with no camera permission needed

## Project layout

```
app/src/main/kotlin/com/sixeven/liftlog/
├── data/        Room entities and DAOs, DataStore settings, remote clients, repositories
├── domain/      Pure Kotlin rules, unit-tested
│   ├── points/     points, personal records, ranks
│   ├── strength/   estimated max, next-set suggestions
│   ├── body/       BMI, waist-to-height, weight trend, input parsing
│   ├── food/       nutrition targets, food catalog, coach rules
│   └── catalog/    body-part groups, rep schemes
├── di/          Hilt modules and database migrations
└── ui/          Compose screens: workout, food, progress, history, profile, onboarding, theme
```

## Documentation

- [docs/FEATURES.md](docs/FEATURES.md): every feature and how it works
- [TESTING.md](TESTING.md): manual test checklist
- [DECISIONS.md](DECISIONS.md): implementation decisions and the reasons for them

## Privacy

- Your profile, workouts, weigh-ins and food log stay on the device. Uninstalling the app or using **Reset all data** removes them.
- The exercise catalog is downloaded from Supabase using a public read-only key.
- Food searches and barcode lookups send only the search text or barcode to Open Food Facts, with a generic app name and no personal data.

## Credits

Exercise illustrations are by Bryl Lim and Everkinetic, under [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/). Athlete avatars are original LiftLog artwork. Packaged food data comes from [Open Food Facts](https://world.openfoodfacts.org/) (ODbL).

Calorie and food values are estimates and not medical advice.
