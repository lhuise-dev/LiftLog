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
