package com.chuica.catalogo.ui.state

import com.chuica.catalogo.data.remote.SupabaseHttpException
import com.chuica.catalogo.data.remote.SupabaseNetworkException
import com.chuica.catalogo.data.remote.SupabaseNotConfiguredException

/** Estado genérico de una carga de datos desde Supabase. */
sealed interface UiLoad<out T> {
    data object Loading : UiLoad<Nothing>
    data class Error(val message: String) : UiLoad<Nothing>
    data class Ready<T>(val data: T) : UiLoad<T>
}

/** Traduce errores técnicos a mensajes claros para mostrar en pantalla. */
fun Throwable.toUserMessage(): String = when (this) {
    is SupabaseNotConfiguredException ->
        message ?: "Configura SUPABASE_URL y SUPABASE_ANON_KEY en local.properties."

    is SupabaseHttpException -> when (statusCode) {
        401, 403 ->
            "Supabase rechazó la solicitud (HTTP $statusCode). Revisa la anon key y las políticas RLS."
        404 ->
            "No se encontró la tabla en Supabase (HTTP 404). ¿Ejecutaste supabase/schema.sql?"
        else ->
            "Supabase respondió con un error (HTTP $statusCode)."
    }

    is SupabaseNetworkException ->
        "No se pudo conectar con Supabase. Revisa tu conexión a internet e inténtalo de nuevo."

    else -> message ?: "Ocurrió un error inesperado."
}
