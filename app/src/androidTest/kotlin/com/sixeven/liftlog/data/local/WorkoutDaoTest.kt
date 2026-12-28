package com.sixeven.liftlog.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sixeven.liftlog.data.model.SetType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WorkoutDaoTest {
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
    fun savesAndLoadsWorkoutWithItsSets() = runBlocking {
        database.workoutDao().insert(
            WorkoutEntity(
                id = "workout-1",
                routineId = null,
                startedAt = 1_000L,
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
        database.workoutDao().insertSet(
            SetEntity(
                id = "set-1",
                workoutExerciseId = "workout-exercise-1",
                setNumber = 1,
                weightKg = 80.0,
                reps = 8,
                setType = SetType.WORKING.name,
                isCompleted = true
            )
        )

        val session = database.workoutDao().observeById("workout-1").first()

        assertEquals("workout-1", session?.workout?.id)
        assertEquals("Bench Press", session?.exercises?.single()?.exercise?.exerciseName)
        assertEquals(80.0, session?.exercises?.single()?.sets?.single()?.weightKg ?: 0.0, 0.0)
        assertTrue(session?.exercises?.single()?.sets?.single()?.isCompleted == true)
    }
}
