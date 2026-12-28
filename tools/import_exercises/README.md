# Exercise catalog import

1. Clone `https://github.com/bryllim/workout-guide` locally. The importer reads
   the canonical manifest and SVGs from
   `packages/workout-guide/manifest.json` and `packages/workout-guide/assets`.
2. Run `supabase/migrations/202612280001_content_catalog.sql` in the Supabase
   SQL editor using an administrator account. It creates the read-only content
   tables/policies, public-read buckets, and default rank/avatar rows.
3. Validate the checkout without credentials:

   ```powershell
   python tools/import_exercises/import_exercises.py --repo C:\src\workout-guide --validate-only
   ```

4. Set `SUPABASE_URL` and `SUPABASE_SERVICE_ROLE_KEY` in the local shell, then
   run the same command without `--validate-only`. The importer uploads SVGs to
   `exercise-media/exercises/{slug}/{frame}.svg` and upserts the catalog through
   the PostgREST API. It also uploads the six bundled stock avatars to the
   `avatars` bucket.

The service-role key is used only by this developer-machine script. Do not pass
it through command-line arguments, commit it, or add it to the Android app.

The upstream manifest has `id`, `slug`, `name`, `exerciseType`, `equipment`,
`primaryMuscle`, `secondaryMuscles`, `isStretch`, `frames`, and attribution
fields. It does **not** contain exercise instructions or a separate category.
The importer maps `exerciseType` to `category`, stores an empty instructions
array, and preserves frame paths as Storage object paths. See `DECISIONS.md`.
