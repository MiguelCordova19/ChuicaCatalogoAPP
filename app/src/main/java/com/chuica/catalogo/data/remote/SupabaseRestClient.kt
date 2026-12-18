package com.chuica.catalogo.data.remote

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class SupabaseNotConfiguredException : Exception(
    "Supabase no está configurado. Agrega SUPABASE_URL y SUPABASE_ANON_KEY en " +
        "ChuicaCatalogoAPP/local.properties y vuelve a compilar la app."
)

class SupabaseHttpException(
    val statusCode: Int,
    val responseBody: String,
) : Exception("Supabase respondió HTTP $statusCode")

class SupabaseNetworkException(cause: Throwable) :
    Exception("No se pudo conectar con Supabase", cause)

data class RestResponse(
    val body: String,
    val totalCount: Int?,
)

/**
 * Cliente mínimo para la API REST que Supabase genera automáticamente sobre
 * PostgreSQL (PostgREST) y que vive en `https://<proyecto>.supabase.co/rest/v1`.
 *
 * La app usa la `anon key` (clave pública) y solo lee datos: las políticas RLS
 * definidas en `supabase/schema.sql` impiden que la app escriba en las tablas.
 */
class SupabaseRestClient(
    private val baseUrl: String,
    private val apiKey: String,
    private val client: OkHttpClient = defaultClient(),
) {
    val isConfigured: Boolean
        get() = baseUrl.isNotBlank() && apiKey.isNotBlank()

    suspend fun get(
        path: String,
        query: List<Pair<String, String>> = emptyList(),
        countExact: Boolean = false,
    ): RestResponse {
        if (!isConfigured) throw SupabaseNotConfiguredException()

        val normalizedBase = baseUrl.trim().trimEnd('/')
        val urlBuilder = (normalizedBase + "/rest/v1/" + path.trimStart('/'))
            .toHttpUrlOrNull()
            ?.newBuilder()
            ?: throw SupabaseNotConfiguredException()
        query.forEach { (name, value) -> urlBuilder.addQueryParameter(name, value) }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("apikey", apiKey)
            .header("Authorization", "Bearer $apiKey")
            .header("Accept", "application/json")
            .apply { if (countExact) header("Prefer", "count=exact") }
            .get()
            .build()

        return withContext(Dispatchers.IO) {
            try {
                client.newCall(request).execute().use { response ->
                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        throw SupabaseHttpException(response.code, body.take(500))
                    }
                    val total = response.header("Content-Range")
                        ?.substringAfterLast('/')
                        ?.toIntOrNull()
                    RestResponse(body = body, totalCount = total)
                }
            } catch (e: IOException) {
                throw SupabaseNetworkException(e)
            }
        }
    }

    private companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .build()
    }
}
