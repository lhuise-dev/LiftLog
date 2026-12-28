package com.sixeven.liftlog.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sixeven.liftlog.data.local.LiftLogDatabase
import com.sixeven.liftlog.data.local.ProfileEntity
import com.sixeven.liftlog.data.local.SetEntity
import com.sixeven.liftlog.data.local.WorkoutEntity
import com.sixeven.liftlog.data.local.WorkoutExerciseEntity
import com.sixeven.liftlog.data.model.SetType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProgressRepositoryTest {
    private lateinit var database: LiftLogDatabase

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, LiftLogDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun finishPersistsScoreAndDeletingWorkoutRecalculatesLedger() = runBlocking {
        val now = System.currentTimeMillis()
        database.profileDao().saveProfile(
            ProfileEntity(
                nickname = "Lifter",
                avatarId = "avatar-1",
                unit = "KG",
                defaultRestSeconds = 90,
                weeklyGoal = 3,
                createdAt = now
            )
        )
        database.workoutDao().insert(
            WorkoutEntity(
                id = "workout-1",
                routineId = null,
                startedAt = now - 20 * 60 * 1_000L,
                endedAt = null,
                notes = "",
                pointsEarned = 0
            )
        )
        database.workoutDao().insertExercise(
            WorkoutExerciseEntity(
                id = "workout-exercise-1",
                workoutId = "workout-1",
                exerciseSlug = "bench-press",
                exerciseName = "Bench Press",
                position = 0
            )
        )
        repeat(3) { index ->
            database.workoutDao().insertSet(
                SetEntity(
                    id = "set-${index + 1}",
                    workoutExerciseId = "workout-exercise-1",
                    setNumber = index + 1,
                    weightKg = 80.0,
                    reps = 8,
                    setType = SetType.WORKING.name,
                    isCompleted = true
                )
            )
        }
        val repository = ProgressRepository(
            database = database,
            workoutDao = database.workoutDao(),
            pointsLedgerDao = database.pointsLedgerDao(),
            personalRecordDao = database.personalRecordDao(),
            progressStateDao = database.progressStateDao(),
            profileDao = database.profileDao(),
            rankTierDao = database.rankTierDao()
        )

        val finish = repository.finishWorkout("workout-1", "")

        assertEquals(156, finish.workoutPoints)
        assertEquals(156, database.pointsLedgerDao().getTotalPoints())
        assertEquals(156, database.workoutDao().getWorkoutOnce("workout-1")?.pointsEarned)

        repository.deleteWorkoutAndRecalculate("workout-1")

        assertEquals(0, database.pointsLedgerDao().getTotalPoints())
        assertNull(database.workoutDao().getWorkoutOnce("workout-1"))
        assertEquals(emptyList<com.sixeven.liftlog.data.local.PersonalRecordEntity>(),
            database.personalRecordDao().observeAll().first())
    }
}
