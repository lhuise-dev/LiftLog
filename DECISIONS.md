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
