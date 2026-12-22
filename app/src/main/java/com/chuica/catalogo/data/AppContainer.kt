package com.chuica.catalogo.data

import android.content.Context
import com.chuica.catalogo.BuildConfig
import com.chuica.catalogo.data.cache.CatalogCache
import com.chuica.catalogo.data.cache.ImagePrefetcher
import com.chuica.catalogo.data.remote.SupabaseRealtimeClient
import com.chuica.catalogo.data.remote.SupabaseRestClient
import com.chuica.catalogo.data.repository.CatalogRepository

/**
 * Dependencias compartidas por toda la app (se crean una sola vez).
 */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext

    private val supabase = SupabaseRestClient(
        baseUrl = BuildConfig.SUPABASE_URL,
        apiKey = BuildConfig.SUPABASE_ANON_KEY,
    )

    private val catalogCache = CatalogCache(appContext)

    val catalogRepository: CatalogRepository = CatalogRepository(
        api = supabase,
        cache = catalogCache,
        isOnline = { NetworkStatus.isOnline(appContext) },
        prefetchImages = { urls -> ImagePrefetcher.prefetch(appContext, urls) },
        downloadImages = { urls, onProgress ->
            ImagePrefetcher.download(appContext, urls, onProgress)
        },
    )

    /** Escucha cambios de Supabase en tiempo real (si está disponible). */
    val realtime: SupabaseRealtimeClient = SupabaseRealtimeClient(
        baseUrl = BuildConfig.SUPABASE_URL,
        apiKey = BuildConfig.SUPABASE_ANON_KEY,
    ).also { it.start() }
}
