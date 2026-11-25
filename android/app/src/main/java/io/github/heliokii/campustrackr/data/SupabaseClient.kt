package io.github.heliokii.campustrackr.data

import io.github.heliokii.campustrackr.BuildConfig
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.functions.Functions
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import io.ktor.client.engine.okhttp.OkHttp

object Backend {
    val url: String = BuildConfig.SUPABASE_URL
    val publishableKey: String = BuildConfig.SUPABASE_PUBLISHABLE_KEY

    @Volatile
    private var demoOverride: Boolean? = null

    fun setDemoForTesting(demo: Boolean?) {
        demoOverride = demo
    }

    /** No keys at build time means demo mode: sample data, accounts off. */
    val isDemo: Boolean
        get() = demoOverride ?: (url.isBlank() || publishableKey.isBlank())

    val client: SupabaseClient by lazy {
        require(!isDemo) { "Supabase client accessed in demo mode" }
        createSupabaseClient(supabaseUrl = url, supabaseKey = publishableKey) {
            httpEngine = OkHttp.create()
            install(Auth)
            install(Postgrest)
            install(Storage)
            install(Realtime)
            install(Functions)
        }
    }
}
