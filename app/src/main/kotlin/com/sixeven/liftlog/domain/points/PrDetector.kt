package com.sixeven.liftlog.domain.points

import com.sixeven.liftlog.data.model.SetType

object PrDetector {
    private const val EPLEY_REPS_MAX = 12

    fun detect(workouts: List<ScoringWorkout>): PrDetectionResult {
        val sorted = workouts
            .filter { it.endedAt != null }
            .sortedWith(compareBy<ScoringWorkout> { it.endedAt }.thenBy { it.id })
        val currentRecords = linkedMapOf<Pair<String, PersonalRecordType>, PrAchievement>()
        val repFrontiers = mutableMapOf<String, MutableList<RepCandidate>>()
        val achievements = mutableMapOf<String, MutableList<PrAchievement>>()

        sorted.forEach { workout ->
            val achievedAt = checkNotNull(workout.endedAt)
            workout.exercises.forEach exerciseLoop@{ exercise ->
                val sets = exercise.sets.filter {
                    it.isCompleted &&
                        it.type == SetType.WORKING &&
                        it.reps > 0 &&
                        it.weightKg.isFinite() &&
                        it.weightKg >= 0.0
                }
                if (sets.isEmpty()) return@exerciseLoop

                val maxWeight = sets.maxByOrNull { it.weightKg }
                if (maxWeight != null) {
                    updateNumericRecord(
                        currentRecords,
                        achievements,
                        workout,
                        exercise,
                        PersonalRecordType.MAX_WEIGHT,
                        maxWeight.weightKg,
                        maxWeight.weightKg,
                        achievedAt
                    )
                }

                val estimatedMax = sets
                    .filter { it.reps in 1..EPLEY_REPS_MAX }
                    .maxOfOrNull { it.weightKg * (1.0 + it.reps / 30.0) }
                if (estimatedMax != null) {
                    updateNumericRecord(
                        currentRecords,
                        achievements,
                        workout,
                        exercise,
                        PersonalRecordType.EST_1RM,
                        estimatedMax,
                        null,
                        achievedAt
                    )
                }

                val frontier = repFrontiers.getOrPut(exercise.slug) { mutableListOf() }
                val hasPreviousRepRecord = frontier.isNotEmpty()
                val newRepRecords = sets.filter { candidate ->
                    frontier.none { prior ->
                        prior.weightKg >= candidate.weightKg && prior.reps >= candidate.reps
                    }
                }
                val bestRepCandidate = newRepRecords.maxWithOrNull(
                    compareBy<ScoringSet> { it.reps }.thenBy { it.weightKg }
                )
                if (bestRepCandidate != null) {
                    val key = exercise.slug to PersonalRecordType.MAX_REPS
                    val displayedRecord = currentRecords[key]
                    if (
                        displayedRecord == null ||
                        bestRepCandidate.reps > displayedRecord.value ||
                        (                        bestRepCandidate.reps.toDouble() == displayedRecord.value &&
                            bestRepCandidate.weightKg > (displayedRecord.weightKg ?: 0.0))
                    ) {
                        currentRecords[key] = achievement(
                            workout,
                            exercise,
                            PersonalRecordType.MAX_REPS,
                            bestRepCandidate.reps.toDouble(),
                            bestRepCandidate.weightKg,
                            achievedAt
                        )
                    }
                    if (hasPreviousRepRecord) {
                        achievements.getOrPut(workout.id) { mutableListOf() }.add(
                            achievement(
                                workout,
                                exercise,
                                PersonalRecordType.MAX_REPS,
                                bestRepCandidate.reps.toDouble(),
                                bestRepCandidate.weightKg,
                                achievedAt
                            )
                        )
                    }
                }
                updateRepFrontier(frontier, sets)

                val volume = sets.sumOf { it.weightKg * it.reps }
                updateNumericRecord(
                    currentRecords,
                    achievements,
                    workout,
                    exercise,
                    PersonalRecordType.VOLUME,
                    volume,
                    null,
                    achievedAt
                )
            }
        }

        return PrDetectionResult(
            achievementsByWorkout = achievements.mapValues { it.value.toList() },
            currentRecords = currentRecords.values.toList()
        )
    }

    private fun updateNumericRecord(
        records: MutableMap<Pair<String, PersonalRecordType>, PrAchievement>,
        achievements: MutableMap<String, MutableList<PrAchievement>>,
        workout: ScoringWorkout,
        exercise: ScoringExercise,
        type: PersonalRecordType,
        value: Double,
        weightKg: Double?,
        achievedAt: Long
    ) {
        val key = exercise.slug to type
        val current = records[key]
        if (current == null || value > current.value) {
            val record = achievement(workout, exercise, type, value, weightKg, achievedAt)
            records[key] = record
            if (current != null) {
                achievements.getOrPut(workout.id) { mutableListOf() }.add(record)
            }
        }
    }

    private fun updateRepFrontier(frontier: MutableList<RepCandidate>, sets: List<ScoringSet>) {
        sets.forEach { set ->
            frontier.removeAll { existing ->
                set.weightKg >= existing.weightKg && set.reps >= existing.reps
            }
            if (
                frontier.none { existing ->
                    existing.weightKg >= set.weightKg && existing.reps >= set.reps
                }
            ) {
                frontier += RepCandidate(set.weightKg, set.reps)
            }
        }
    }

    private fun achievement(
        workout: ScoringWorkout,
        exercise: ScoringExercise,
        type: PersonalRecordType,
        value: Double,
        weightKg: Double?,
        achievedAt: Long
    ) = PrAchievement(
        exerciseSlug = exercise.slug,
        exerciseName = exercise.name,
        type = type,
        value = value,
        weightKg = weightKg,
        workoutId = workout.id,
        achievedAt = achievedAt
    )

    private data class RepCandidate(val weightKg: Double, val reps: Int)
}
