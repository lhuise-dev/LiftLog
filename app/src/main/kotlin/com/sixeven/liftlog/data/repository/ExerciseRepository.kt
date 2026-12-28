package com.sixeven.liftlog.data.repository

import com.sixeven.liftlog.data.local.ExerciseDao
import com.sixeven.liftlog.data.local.ExerciseEntity
import com.sixeven.liftlog.data.model.Exercise
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

@Singleton
class ExerciseRepository @Inject constructor(
    private val exerciseDao: ExerciseDao
) {
    val exercises: Flow<List<Exercise>> = combine(
        exerciseDao.observeCatalog(),
        exerciseDao.observeCustomExercises()
    ) { catalog, custom ->
        (catalog + custom).map(ExerciseEntity::toModel)
            .sortedBy { it.name.lowercase() }
    }

    fun exercise(slug: String): Flow<Exercise?> =
        exerciseDao.observeBySlug(slug).map { it?.toModel() }

    suspend fun createCustomExercise(
        name: String,
        muscle: String,
        equipment: String
    ) {
        val cleanName = name.trim()
        val cleanMuscle = muscle.trim()
        val cleanEquipment = equipment.trim()
        require(cleanName.isNotEmpty()) { "Exercise name is required." }
        require(cleanMuscle.isNotEmpty()) { "Muscle group is required." }
        require(cleanEquipment.isNotEmpty()) { "Equipment is required." }

        exerciseDao.insertCustom(
            ExerciseEntity(
                slug = "custom-${UUID.randomUUID()}",
                name = cleanName,
                primaryMuscles = listOf(cleanMuscle),
                secondaryMuscles = emptyList(),
                equipment = cleanEquipment,
                category = null,
                instructions = emptyList(),
                framePaths = emptyList(),
                isCustom = true,
                customMuscle = cleanMuscle,
                customEquipment = cleanEquipment
            )
        )
    }
}
