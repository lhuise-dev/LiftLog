# LiftLog manual test checklist

Run the automated checks before manual testing:

- `.\gradlew.bat :app:testDebugUnitTest`
- `.\gradlew.bat :app:compileDebugAndroidTestKotlin`
- `.\gradlew.bat :app:connectedDebugAndroidTest` (requires an attached device)
- `.\gradlew.bat :app:assembleDebug`

## Onboarding and profile

- Install and launch with no network; create a 2–20 character nickname, choose
  an avatar and weight unit, and verify onboarding completes.
- Try an invalid/blank nickname and verify it cannot be saved.
- Change nickname, avatar, units, default rest time, and weekly workout goal;
  save, restart the app, and verify the values persist.
- Open Credits and verify the artwork and license/source links.

## Exercise content and offline use

- With network access, let the exercise catalog load; search and filter it,
  open an exercise, and verify its three illustrations animate.
- Pull to refresh, then disable networking and verify the cached catalog and
  illustrations remain available.
- With an empty catalog and no network, verify the retry/offline state is
  shown and custom exercises can still be created and used.

## Workouts, routines, and rest timer

- Create, edit, start, and delete a routine.
- Start a workout, add exercises, enter sets, change set types, and complete a
  set; verify previous-session values and the rest timer controls.
- Lock the device while the rest timer is running and verify its notification
  and vibration. On Android 13+, verify the notification permission prompt.
- Force-stop/reopen during an active workout and verify the workout can resume.
- Discard a workout and verify it does not appear in history.

## Points, PRs, ranks, and history

- Finish a workout with fewer than three completed working sets and verify it
  earns no points; repeat with a duration under ten minutes.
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
