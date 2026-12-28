package com.sixeven.liftlog.data.remote

import android.net.Uri
import com.sixeven.liftlog.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.from
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SupabaseClientProvider @Inject constructor() {
    private val baseUrl = BuildConfig.SUPABASE_URL.trimEnd('/')
    private val anonKey = BuildConfig.SUPABASE_ANON_KEY

    private val client: SupabaseClient? by lazy {
        if (baseUrl.isBlank() || anonKey.isBlank()) {
            null
        } else {
            createSupabaseClient(baseUrl, anonKey) {
                install(Postgrest)
            }
        }
    }

    fun requireClient(): SupabaseClient = client
        ?: throw IllegalStateException(
            "The exercise catalog is not configured. Add SUPABASE_URL and " +
                "SUPABASE_ANON_KEY to local.properties and rebuild."
        )

    fun publicStorageUrl(bucket: String, objectPath: String): String? {
        if (baseUrl.isBlank()) return null
        return "$baseUrl/storage/v1/object/public/${Uri.encode(bucket)}/" +
            Uri.encode(objectPath, "/")
    }
}
