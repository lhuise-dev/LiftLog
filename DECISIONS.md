# Implementation decisions

- The verified `packages/workout-guide/manifest.json` has 302 exercises and
  three 512 × 512 SVG frames per exercise. It supplies `primaryMuscle`,
  `secondaryMuscles`, `equipment`, and `exerciseType`, but no instructions or
  separate `category`. The importer maps `exerciseType` to `category` and
  stores an empty `instructions` array; it does not invent exercise guidance.
- Exercise images are credited to Bryl Lim and Everkinetic under CC BY-SA 4.0.
  The upstream manifest identifies 76 vector-traced first-frame adaptations
  and records their changes. LiftLog does not modify the supplied illustrations.
- Stock avatar presets are original LiftLog illustrations; they are bundled in
  the app and imported to the public `avatars` bucket by the catalog importer.
- Supabase deployment and catalog upload require a project URL and a service
  role key supplied by the project owner. Those credentials are not present in
  this workspace. The app is configured to receive only the anon key; the
  import script reads the service role key from the local process environment.
- A workout blocked by the two-awards-per-day limit earns no points and does
  not count toward the weekly goal. This keeps weekly progress aligned with
  the prompt's definition of valid point-earning workouts.
- The 300-point cap is applied to base workout awards in reverse award order,
  trimming the last award first. Weekly-goal and streak bonuses are added
  afterward and are intentionally outside that cap, as specified.
- Points and current personal records are rebuilt from finished workout
  history in the same Room transaction after a finish, past-set edit, or
  deletion. The ledger sum remains the only source of truth for total points.
- The UI originally used only a fixed dark "Gym Floor" palette (a light
  version was added later; see Light mode below) (charcoal base, electric-lime
  primary, ember accent) instead of Material dynamic color. The supplied
  exercise illustrations are white silhouettes, so they need a dark surface
  to be legible, and a fixed brand palette keeps the app consistent across
  devices.
- After onboarding, Train opens on body-part focus cards. The eight groups and
  their catalog-muscle mapping live in `domain/catalog/BodyPart.kt`; an
  exercise belongs to every group that matches one of its primary muscles.
- Set and rep recommendations are general goal-based ranges chosen by
  exercise type (`domain/catalog/RepSchemes`), not exercise-specific coaching.
  The preview's tips are labeled as general training tips for the same reason,
  and the catalog's empty `instructions` are still not invented.
- The movement preview shows each frame for about 1.7 s by default (was
  0.6 s), cross-fades preloaded frames, and offers pause, step, swipe and a
  Slow/Normal/Fast speed toggle.
- Avatars are eight original athlete illustrations. Bundled avatars always use
  the in-app art and names, even if the remote catalog still lists the older
  color-named presets; migration `202612280002_athlete_avatars.sql` updates
  the remote rows when applied.
- The points rule itself is unchanged (10 minutes and 3 completed working
  sets). Testers read zero-point workouts as a bug, so the active workout now
  shows a live checklist toward those thresholds and confirms before finishing
  a workout that will not earn points.
- While the rest timer runs, unchecked sets are locked; the user ends the rest
  (or lets it expire) to log the next set. Completed sets can still be
  unchecked to correct mistakes.
- First-run tips are spotlight tours per screen (Train, exercise preview,
  workout). A tour counts as seen only when finished or skipped, so one that
  is interrupted is offered again. Seen tours are stored in DataStore, cleared
  by Reset all data, and replayable from Profile.
- Training goal and experience level replace the earlier Beginner /
  Intermediate / Advanced plan labels. Each exercise offers one plan per goal
  (Muscle, Strength, Lean, Endurance); experience changes only the number of
  sets. Plans never drop below 3 sets so a single exercise done as suggested
  still meets the 3-working-set points rule. Points and ranks stay
  goal-neutral.
- Gender is not used for training: nothing in LiftLog's plans or scoring
  differs by sex. (Later, an optional sex field was added only for calorie
  estimates; see Body tracking below.)
- Goal and experience are nullable profile columns (Room v5, migration 4→5)
  so profiles created earlier are prompted to choose instead of being given a
  silent default. Choosing a goal sets the default rest timer, which the user
  can still edit.
- Body tracking (Room v6, migration 5→6): optional height, birth year, sex and
  goal weight on the profile, plus a `body_metrics` weigh-in table with one
  entry per day. Sex is optional and used only for calorie estimates.
- BMI uses the WHO expert consultation's action points for Asian adults
  (overweight from 23, obese from 27.5) because most users are in the
  Philippines. The Asia-Pacific 25 obese cut-off labelled ordinary muscular
  lifters "Obese", so the 27.5 point was chosen. BMI always shows next to
  waist-to-height (under 0.5 healthy), and is hidden for under-18s.
- The weight trend is an exponentially smoothed average (10% per day), as in
  common weight-trend apps, so single heavy days barely move it.
- Next-set suggestions use double progression: add 2.5 kg (upper) / 5 kg
  (lower body), or 5 / 10 lb, only once every working set reached the rep
  target; otherwise repeat the weight. Bodyweight moves add one rep. Timed
  and cardio work get no suggestion. Suggestions never change sets without
  the user tapping Use.
- Smartwatch sync was dropped at the user's request.
- Height, weight, waist and goal weight are edited in bottom sheets that save
  immediately (shared BodyEditorViewModel), not in the Profile form, because
  testers entered a height and left Profile without pressing Save. Heights
  and waists can be typed in cm or feet/inches (stored metric; the choice is
  kept in DataStore). Waists outside 50–200 cm are rejected as typos.
- Food tracking (Room v7, migration 6→7): a `food_log` table stores each
  entry with its nutrition copied in, so later changes to a food's data never
  rewrite past days. The profile gains activity level, a coach calorie
  adjustment (limited to ±500) and the last check-in day.
- Targets use Mifflin-St Jeor × activity factor. The direction comes from the
  goal weight (±1 kg), otherwise from the training goal. Loss is the smaller
  of 20% of maintenance or 0.75% of body weight a week. Gain is the smaller of
  10% or 400 kcal. Protein is 1.6–2.2 g/kg of weight, capped at the weight
  for BMI 25 so it isn't inflated by body fat. Fat is 25% of calories, and
  carbs are the rest. No targets under 18, calorie floors by sex, and no
  deficit when underweight. A "not medical advice" note is always shown.
- The coach is rule-based, not an AI chat (user's choice). Tips pick foods
  from the built-in list by goal: filling, high-protein foods for loss and
  calorie-dense foods for gain. The weekly check-in compares the weight trend
  across about 7 days and only proposes a change, which the user must accept.
- Food data: built-in list for common Filipino and gym foods (works offline),
  plus Open Food Facts for packaged foods and barcodes. Requests send only the
  search text or barcode, with a generic User-Agent and no personal data.
  Barcodes use Google's code scanner, so LiftLog needs no camera permission.
- Light mode: colors come from a palette provided through composition
  (LiftColors reads the current one), with a dark and a light version. The
  light palette uses deeper accents (e.g. lime #5B7D00) for at least 4.5:1
  text contrast on white. The white exercise line art is inverted with a
  color matrix in light mode instead of storing a second set of images.
  Dark stays the default because the app was designed for it.
