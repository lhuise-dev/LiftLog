package com.sixeven.liftlog.data.repository

import com.sixeven.liftlog.data.model.Exercise
import com.sixeven.liftlog.data.remote.SupabaseClientProvider
import javax.inject.Inject
import javax.inject.Singleton

/** Resolves exercise illustration paths to loadable image URLs. */
@Singleton
class ExerciseMedia @Inject constructor(
    private val supabase: SupabaseClientProvider
) {
    fun frames(exercise: Exercise): List<String> =
        exercise.framePaths.mapNotNull { supabase.publicStorageUrl(BUCKET, it) }

    fun thumbnail(exercise: Exercise): String? =
        exercise.framePaths.firstOrNull()?.let { supabase.publicStorageUrl(BUCKET, it) }

    private companion object {
        const val BUCKET = "exercise-media"
    }
}
