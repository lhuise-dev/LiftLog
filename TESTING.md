# LiftLog manual test checklist

Run the automated checks before manual testing:

- `.\gradlew.bat :app:testDebugUnitTest`
- `.\gradlew.bat :app:compileDebugAndroidTestKotlin`
- `.\gradlew.bat :app:connectedDebugAndroidTest` (requires an attached device)
- `.\gradlew.bat :app:assembleDebug`

## Onboarding and profile

- Install and launch with no network; step through the three onboarding steps
  (nickname, avatar, weight unit), use Back between steps, and verify
  onboarding completes on "Let's lift".
- Verify all eight athlete avatars render in onboarding and Profile, and the
  chosen avatar appears on Train and Profile.
- Try an invalid/blank nickname and verify it cannot be saved.
- Change nickname, avatar, units, default rest time, and weekly workout goal;
  save, restart the app, and verify the values persist.
- Open Credits and verify the artwork and license/source links.

## Goal and experience

- In onboarding, verify steps 3 and 4 ask for a goal (Build muscle, Get
  stronger, Lose fat, Stay fit) and an experience level (New, Some,
  Experienced), and that the rest timer starts at the goal's rest (90 s,
  150 s, 45 s, 45 s).
- Upgrade from a build without goals: verify existing data is kept and Train
  shows "Set your training goal", which opens Profile; after saving a goal the
  card disappears.
- In Profile, change the goal and verify the rest timer follows it (still
  editable) and Train shows "Goal: …". With Lose fat, Cardio & Mobility leads
  the grid and a cardio tip shows; Stay fit shows its own tip.
- Open an exercise and verify four plans (Muscle, Strength, Lean, Endurance),
  the goal's plan preselected and marked with a dot, and list badges matching
  the goal. New removes one set (never below 3); Experienced adds one (max 5).

## Body and strength tracking

- Upgrade from the previous build: verify the profile, workouts and points
  are kept (database v5 → v6).
- Onboarding step 6 "Your body" (height + weight side by side) and step 7
  "Your goal weight" are each optional with Skip for now. Step 7 shows how
  much to lose/gain and the healthy range for the height. The weight entered
  becomes the first weigh-in. Age and sex are not asked in onboarding.
- Profile sections, in order: Your goal → Goal weight → Your body →
  Identity → Training → Calorie estimates (age, sex). Goal weight and Your
  body are summary rows (e.g. "5′7″ · 70 kg · BMI 24.2") that open a sheet
  and save on the spot; Save changes never touches height or goal weight.
- Measurements sheet (Progress → Body "Add measurements"/"Log weight", the BMI
  card, Profile → Your body): height in cm or ft + in (choice remembered),
  weight, optional waist (cm or in). A live BMI shows while typing. Saving an
  unchanged weight does not add a weigh-in. Waists outside 50–200 cm are
  refused, and old impossible waists are ignored.
- Progress → Body: delete a weigh-in; logging again the same day replaces it.
- BMI uses Asian adult ranges (healthy 18.5–22.9, overweight 23–27.4, obese
  27.5+). Without height it asks for it; under 18 it explains growth charts.
  Waist ÷ height under 0.5 shows Healthy. A high BMI with a healthy waist
  says the extra weight is likely muscle.
- Progress → Strength: each weighted exercise shows estimated max, a trend,
  change this month and best sets (one chip per weight).
- Workout: an exercise done before shows "Try X × reps" (adds 2.5 kg upper /
  5 kg lower body, or 5 / 10 lb, once every set hit the target; otherwise
  repeat the weight). Use fills the open sets. Beating an earlier heaviest
  weight or estimated max shows "New PR!" and a trophy on that set.
- Summary: records group per exercise with values; a first-time exercise
  shows "Starting numbers" instead of personal records.

## Food tracking and coach

- Upgrade from the previous build: profile, workouts, weigh-ins and points
  are kept (database v6 → v7, adds the `food_log` table and three profile
  columns).
- Tabs are Train · Food · Progress · Profile. Workout history is now the
  fourth tab inside Progress.
- Train shows a "Today's food" strip (kcal left, protein to go, small ring)
  that opens Food. Without targets it asks to set them up.
- Food → Set up targets: pick how active you are, enter age and optional
  sex; height/weight and goal weight open the same sheets as Profile.
  Example: male, 28, 170 cm, 70 kg, goal 65 kg, Active → 2,020 kcal,
  140 g protein, 241 g carbs, 55 g fat.
- Safety: under 18 shows no calorie target. Targets never go below
  1,200 (female) / 1,500 (male) / 1,350 kcal. A deficit is refused when the
  BMI is under 18.5. Weight loss is capped at about 0.75% of body weight a
  week.
- Four meal cards with +. Add food: search LiftLog's ~70 common foods
  (Filipino staples included), Recent, "Search packaged foods" (Open Food
  Facts, needs internet), Scan barcode (Google code scanner), Quick add
  (kcal and optional macros). Pick servings (±0.5) and meal before adding.
- Tap a logged food to change servings or meal, or Remove it.
- Coach tips show for today only: a first-meal tip, protein left, calories
  left late in the day, over target, or on track. Each tip lists foods that
  fit; tapping one logs 1 serving to the meal for the current time.
- Weekly check-in appears once a week with at least 1 week of weigh-ins and
  food logging. It suggests ±100–150 kcal; nothing changes until you tap the
  button. "Undo check-in changes" in Targets resets it.
- Day arrows browse past days; Next is disabled on today.

## Light and dark mode

- Profile → Appearance: System, Light or Dark (dark by default). It changes
  right away, is remembered after restarting, and resets with Reset all data.
- In Light, exercise artwork shows as dark lines, status bar icons turn
  dark, and accent text (lime, orange, teal) uses deeper shades so it stays
  readable on white.
- Food tips list up to 3 suggested foods as full-width rows with an Add
  button.

## Train flow: body part → preview → workout

- On Train, verify the eight focus cards (Chest, Back, Shoulders, Arms, Legs,
  Glutes, Core, Cardio & Mobility) show artwork and exercise counts.
- Open a focus card; filter by sub-muscle and equipment, search, and verify the
  list and its sets × reps badges update.
- Open an exercise; verify the preview plays slowly (about 1.7 s per frame),
  cross-fades without flicker, pauses/resumes on tap, and steps on swipe. The
  screen shows only the name, one muscle/equipment line, three plan options,
  a sets/reps card with the rest time, and the Start button.
- Pick each plan, adjust sets/reps, and tap Start workout; verify the workout
  opens with that many pre-filled sets. With a workout already running, verify
  the button reads "Add to workout" and appends the exercise.

## First-run tips

- After onboarding, verify a spotlight tour appears on Train (weekly card,
  focus cards, bottom navigation), on the first exercise preview (animation,
  plans, Start button), and in the first workout (set card, points checklist,
  Finish button). Next, Skip, Got it, tapping the dim area, and Back all work.
- Verify a finished or skipped tour never reappears, including after a
  restart, and that leaving a screen mid-tour shows that tour again next time.
- Profile → Replay tips shows every tour again; Reset all data also resets them.

## Exercise content and offline use

- With network access, let the exercise catalog load; search and filter it,
  open an exercise, and verify its three illustrations play in the preview.
- Pull to refresh, then disable networking and verify the cached catalog and
  illustrations remain available.
- With an empty catalog and no network, verify the retry/offline state is
  shown and custom exercises can still be created and used.

## Workouts, routines, and rest timer

- Create, edit, start, and delete a routine.
- Start a workout, add exercises, enter sets, tap a set number to cycle
  Working → Warm-up (W) → Drop (D), and complete a set; verify previous-session
  values, the elapsed timer, and the rest timer controls.
- Complete a set and verify the remaining unchecked sets show a lock while the
  rest timer runs; tapping one shows "End the rest timer to log your next set".
  Tap End rest (or let it expire) and verify the next set can be checked.
- Lock the device while the rest timer is running and verify its notification
  and vibration. On Android 13+, verify the notification permission prompt.
- Force-stop/reopen during an active workout and verify the workout can resume.
- Discard a workout and verify it does not appear in history.

## Points, PRs, ranks, and history

- During a workout, verify the points checklist counts completed working sets
  (x/3) and minutes (x/10) and turns to "This workout will earn points".
- Finish a workout with fewer than three completed working sets and verify the
  "Finish without points?" prompt appears, Keep going returns to the workout,
  and Finish anyway saves it with no points; repeat under ten minutes.
- Finish a valid bodyweight workout (0 kg sets) and verify it earns points.
- Finish a valid workout and verify the point breakdown, PRs, and total.
- Finish three valid workouts in a week and verify the weekly and streak
  bonuses; finish a third workout on one day and verify the daily limit.
- Log increasing weight, estimated 1RM, reps, and session volume; verify
  records and per-exercise charts update.
- Earn enough points to cross a rank threshold and verify the rank-up screen,
  rank ladder, Workout header, and Profile badge.
- Edit a past set and delete a past workout; verify points, PRs, rank, and
  charts recalculate.
- Verify history and points breakdowns remain available after restarting.

## Reset and uninstall

- Use Reset all data and confirm; verify the app returns to onboarding and
  profile, routines, workouts, points, and PRs are gone.
- Create local data, uninstall the app, reinstall it, and verify no profile,
  workouts, or progress are restored.
