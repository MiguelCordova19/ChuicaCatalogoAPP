package com.chuica.catalogo.data.favorites

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember

/**
 * Favoritos locales. Persisten en el dispositivo sin necesidad de cuenta.
 * Más adelante se respaldarán en Room cuando llegue el catálogo sincronizado.
 */
class FavoritesStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _ids = mutableStateOf(
        prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
    )

    val ids: State<Set<String>> = _ids

    /**
     * Estado reactivo para un producto concreto. Con derivedStateOf, la tarjeta
     * solo se recompone si cambia SU corazón, no cada vez que se marca otro
     * producto en cualquier parte de la app.
     */
    fun observeFavorite(productId: String): State<Boolean> =
        derivedStateOf { productId in _ids.value }

    fun toggle(productId: String) {
        val current = _ids.value
        val updated = if (productId in current) current - productId else current + productId
        _ids.value = updated
        // apply() escribe en disco en segundo plano. Antes se usaba commit(),
        // que bloqueaba el hilo de UI en cada toque del corazón.
        prefs.edit().putStringSet(KEY_FAVORITES, updated).apply()
    }

    fun clear() {
        _ids.value = emptySet()
        prefs.edit().remove(KEY_FAVORITES).apply()
    }

    private companion object {
        const val PREFS_NAME = "chuica_catalog"
        const val KEY_FAVORITES = "favorites"
    }
}

/**
 * Recuerda el estado de favorito de un producto durante la composición.
 * Se lee dentro del ítem de la lista para que el cambio solo afecte a ese ítem.
 */
@Composable
fun FavoritesStore.rememberFavorite(productId: String): State<Boolean> =
    remember(this, productId) { observeFavorite(productId) }
