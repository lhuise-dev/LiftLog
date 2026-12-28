package com.sixeven.liftlog.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sixeven.liftlog.data.model.Exercise

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val slug: String,
    val name: String,
    val primaryMuscles: List<String>,
    val secondaryMuscles: List<String>,
    val equipment: String,
    val category: String?,
    val instructions: List<String>,
    val framePaths: List<String>,
    @ColumnInfo(defaultValue = "0") val isCustom: Boolean = false,
    val customMuscle: String? = null,
    val customEquipment: String? = null,
    val updatedAt: String? = null
) {
    fun toModel() = Exercise(
        slug = slug,
        name = name,
        primaryMuscles = primaryMuscles,
        secondaryMuscles = secondaryMuscles,
        equipment = equipment,
        category = category,
        instructions = instructions,
        framePaths = framePaths,
        isCustom = isCustom,
        customMuscle = customMuscle,
        customEquipment = customEquipment,
        updatedAt = updatedAt
    )
}
